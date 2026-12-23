-- Run once after V1, in one transaction. Preserve all historical foreign keys.
ALTER TABLE public.listing_images
    DROP CONSTRAINT listing_images_listing_id_fkey,
    ADD CONSTRAINT listing_images_listing_id_fkey FOREIGN KEY (listing_id)
        REFERENCES public.listings (listing_id) ON DELETE CASCADE;

ALTER TABLE public.favorites
    DROP CONSTRAINT favorites_user_id_fkey,
    ADD CONSTRAINT favorites_user_id_fkey FOREIGN KEY (user_id)
        REFERENCES public.users (user_id) ON DELETE CASCADE,
    DROP CONSTRAINT favorites_listing_id_fkey,
    ADD CONSTRAINT favorites_listing_id_fkey FOREIGN KEY (listing_id)
        REFERENCES public.listings (listing_id) ON DELETE CASCADE;

CREATE FUNCTION public.check_deal_offer() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public, pg_temp AS $$
BEGIN
    PERFORM 1 FROM offers
    WHERE offer_id = NEW.offer_id AND status = 'Accepted' FOR SHARE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'A deal requires an accepted offer' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER deal_requires_acceptance
BEFORE INSERT OR UPDATE OF offer_id ON public.deals
FOR EACH ROW EXECUTE FUNCTION public.check_deal_offer();

CREATE FUNCTION public.check_message_author() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public, pg_temp AS $$
BEGIN
    PERFORM 1 FROM offers
    WHERE offer_id = NEW.offer_id
      AND NEW.sender_user_id IN (sender_user_id, receiver_user_id) FOR SHARE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Only offer participants can send messages' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER message_requires_participant
BEFORE INSERT OR UPDATE OF offer_id, sender_user_id ON public.messages
FOR EACH ROW EXECUTE FUNCTION public.check_message_author();

CREATE FUNCTION public.check_review_parties() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public, pg_temp AS $$
BEGIN
    -- V1 already requires distinct users and both receipts for Completed deals.
    PERFORM 1 FROM deals d JOIN offers o USING (offer_id)
    WHERE d.deal_id = NEW.deal_id AND d.status = 'Completed'
      AND NEW.reviewer_user_id IN (o.sender_user_id, o.receiver_user_id)
      AND NEW.reviewed_user_id IN (o.sender_user_id, o.receiver_user_id)
    FOR SHARE OF d, o;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Reviews require both parties of a completed deal' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER review_requires_completed_trade
BEFORE INSERT OR UPDATE OF deal_id, reviewer_user_id, reviewed_user_id ON public.reviews
FOR EACH ROW EXECUTE FUNCTION public.check_review_parties();

-- Keep the existing JDBC column names and ordered JSON text.
CREATE VIEW public.listing_details WITH (security_invoker = true) AS
SELECT l.*, l.xmin::text AS version, u.username, u.is_suspended, r.rating_score,
       (SELECT json_agg(i.image_url ORDER BY i.position)::text
        FROM public.listing_images i WHERE i.listing_id = l.listing_id) AS images
FROM public.listings l JOIN public.users u USING (user_id)
JOIN public.user_ratings r USING (user_id);

CREATE VIEW public.offer_details WITH (security_invoker = true) AS
SELECT o.*, o.xmin::text AS version, s.username AS sender, r.username AS receiver,
       d.deal_id, d.status AS deal_status, d.sender_tracking_code, d.receiver_tracking_code,
       d.sender_received_at, d.receiver_received_at,
       (SELECT json_agg(json_build_object('id', l.listing_id, 'title', l.title, 'role', i.role)
                        ORDER BY i.offer_item_id)::text
        FROM public.offer_items i JOIN public.listings l USING (listing_id)
        WHERE i.offer_id = o.offer_id) AS items
FROM public.offers o JOIN public.users s ON s.user_id = o.sender_user_id
JOIN public.users r ON r.user_id = o.receiver_user_id
LEFT JOIN public.deals d USING (offer_id);

CREATE PROCEDURE public.notify_offer_parties(p_offer_id bigint, p_content text)
LANGUAGE plpgsql SECURITY INVOKER SET search_path = pg_catalog, public, pg_temp AS $$
BEGIN
    INSERT INTO notifications (user_id, offer_id, content)
    SELECT unnest(ARRAY[sender_user_id, receiver_user_id]), offer_id, p_content
    FROM offers WHERE offer_id = p_offer_id;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Offer not found' USING ERRCODE = 'P0002';
    END IF;
END $$;

CREATE PROCEDURE public.cancel_conflicting_offers(p_listing_id bigint)
LANGUAGE plpgsql SECURITY INVOKER SET search_path = pg_catalog, public, pg_temp AS $$
DECLARE
    pending_id bigint;
BEGIN
    -- Spring already holds the listing lock. Direct calls must take the same lock.
    PERFORM 1 FROM listings
    WHERE listing_id = p_listing_id AND status IN ('Locked', 'Removed') FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'The listing must be locked or removed' USING ERRCODE = '23514';
    END IF;

    FOR pending_id IN
        SELECT o.offer_id FROM offers o JOIN offer_items i USING (offer_id)
        WHERE i.listing_id = p_listing_id AND o.status = 'Pending'
        ORDER BY o.offer_id FOR UPDATE OF o
    LOOP
        UPDATE offers SET status = 'Cancelled' WHERE offer_id = pending_id;
        CALL public.notify_offer_parties(pending_id,
            'The listing is no longer available. The offer was cancelled.');
    END LOOP;
END $$;

REVOKE EXECUTE ON FUNCTION public.check_deal_offer(), public.check_message_author(),
    public.check_review_parties() FROM PUBLIC;
REVOKE EXECUTE ON PROCEDURE public.notify_offer_parties(bigint, text),
    public.cancel_conflicting_offers(bigint) FROM PUBLIC;

-- Normal installs create the V1 role first. Schema-only installs stay owner-only.
DO $$
BEGIN
    IF to_regrole('takasla_app') IS NOT NULL THEN
        GRANT SELECT ON public.listing_details, public.offer_details TO takasla_app;
        GRANT EXECUTE ON PROCEDURE public.notify_offer_parties(bigint, text),
            public.cancel_conflicting_offers(bigint) TO takasla_app;
    END IF;
END $$;
