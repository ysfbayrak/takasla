\set ON_ERROR_STOP on
-- Isolated test database only. Negative keys avoid assumptions about identity sequences.
BEGIN;
CREATE FUNCTION pg_temp.verify(ok boolean, label text) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
    IF ok IS NOT TRUE THEN RAISE EXCEPTION 'Failed: %', label; END IF;
END $$;

CREATE FUNCTION pg_temp.expect_error(statement text, expected text) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
    EXECUTE statement;
    RAISE EXCEPTION 'Unexpected success: %', statement;
EXCEPTION WHEN OTHERS THEN
    IF SQLSTATE <> expected THEN RAISE; END IF;
END $$;

DO $$
DECLARE
    ns oid := 'public'::regnamespace;
    counts integer[];
BEGIN
    counts := ARRAY[
        (SELECT count(*) FROM pg_class WHERE relnamespace=ns AND relkind='r'),
        (SELECT count(*) FROM pg_class WHERE relnamespace=ns AND relkind='v'),
        (SELECT count(*) FROM pg_trigger t JOIN pg_class c ON c.oid=t.tgrelid
         WHERE c.relnamespace=ns AND NOT t.tgisinternal AND t.tgenabled='O'),
        (SELECT count(*) FROM pg_proc WHERE pronamespace=ns AND prokind='p'),
        (SELECT count(*) FROM pg_constraint WHERE connamespace=ns AND contype='f' AND confdeltype='c'),
        (SELECT count(*) FROM pg_index i JOIN pg_class c ON c.oid=i.indrelid
         WHERE c.relnamespace=ns AND NOT i.indisunique)
    ];
    RAISE NOTICE 'tables, views, triggers, procedures, cascades, secondary indexes = %', counts;
    PERFORM pg_temp.verify(counts=ARRAY[12,3,3,2,3,8], 'catalog counts');
    PERFORM pg_temp.verify(NOT EXISTS (
        SELECT FROM pg_proc p
        CROSS JOIN LATERAL aclexplode(coalesce(p.proacl, acldefault('f',p.proowner))) a
        WHERE p.pronamespace=ns AND (p.prokind='p' OR p.prorettype='trigger'::regtype)
          AND (p.prosecdef OR a.grantee=0)
    ), 'no privileged or public routine access');
END $$;

INSERT INTO users(user_id,username,email,password_hash) OVERRIDING SYSTEM VALUE VALUES
    (-1,'p3_a','p3a@example.invalid','!'),(-2,'p3_b','p3b@example.invalid','!'),
    (-3,'p3_c','p3c@example.invalid','!'),(-4,'p3_d','p3d@example.invalid','!');
INSERT INTO listings(listing_id,user_id,title,description,category,condition)
OVERRIDING SYSTEM VALUE VALUES
    (-1,-1,'Camera','A','Photo','Used'),(-2,-2,'Lens','B','Photo','New'),
    (-3,-3,'Tripod','C','Photo','Used'),(-4,-1,'Case','D','Photo','New'),
    (-5,-1,'Bag','E','Photo','New');
INSERT INTO listing_images(listing_id,image_url,position) VALUES
    (-1,'second',2),(-1,'first',1),(-4,'case',1);
INSERT INTO favorites(user_id,listing_id) VALUES (-4,-1),(-3,-5),(-3,-1);

-- Test each parent independently. The application cannot hard-delete these parents.
SAVEPOINT cascades;
DELETE FROM listings WHERE listing_id=-4;
SELECT pg_temp.verify(NOT EXISTS(SELECT FROM listing_images WHERE listing_id=-4)
    AND (SELECT count(*) FROM listing_images WHERE listing_id=-1)=2, 'image cascade');
DELETE FROM listings WHERE listing_id=-5;
SELECT pg_temp.verify(NOT EXISTS(SELECT FROM favorites WHERE listing_id=-5)
    AND EXISTS(SELECT FROM favorites WHERE user_id=-3 AND listing_id=-1), 'listing favorite cascade');
DELETE FROM users WHERE user_id=-4;
SELECT pg_temp.verify(NOT EXISTS(SELECT FROM favorites WHERE user_id=-4)
    AND EXISTS(SELECT FROM favorites WHERE user_id=-3 AND listing_id=-1), 'user favorite cascade');
ROLLBACK TO cascades;
SELECT pg_temp.verify(EXISTS(SELECT FROM listing_images WHERE listing_id=-4)
    AND (SELECT count(*) FROM favorites WHERE user_id IN (-3,-4))=3, 'cascade rollback');

INSERT INTO offers(offer_id,sender_user_id,receiver_user_id,status) OVERRIDING SYSTEM VALUE
VALUES (-1,-1,-2,'Accepted'),(-2,-3,-2,'Pending'),(-3,-3,-1,'Pending'),(-4,-3,-2,'Rejected');
INSERT INTO offer_items(offer_id,listing_id,role) VALUES
    (-1,-1,'Offered'),(-1,-2,'Requested'),(-2,-3,'Offered'),(-2,-2,'Requested'),
    (-3,-3,'Offered'),(-3,-4,'Requested'),(-4,-3,'Offered'),(-4,-2,'Requested');
UPDATE listings SET status='Locked' WHERE listing_id IN (-1,-2);

SET LOCAL ROLE takasla_app;
SELECT pg_temp.expect_error('DELETE FROM listings WHERE listing_id=-1','42501');
SELECT pg_temp.expect_error('DELETE FROM users WHERE user_id=-1','42501');
-- PostgreSQL rejects writes to a join view before checking grants.
SELECT pg_temp.verify(NOT has_table_privilege('listing_details','INSERT, UPDATE, DELETE')
    AND NOT has_table_privilege('offer_details','INSERT, UPDATE, DELETE'), 'read-only grants');
SELECT pg_temp.expect_error('DELETE FROM listing_details','55000');
SELECT pg_temp.expect_error('DELETE FROM offer_details','55000');

SAVEPOINT trade;
INSERT INTO deals(deal_id,offer_id) OVERRIDING SYSTEM VALUE VALUES (-1,-1);
SELECT pg_temp.expect_error('INSERT INTO deals(offer_id) VALUES(-2)','23514');
SELECT pg_temp.expect_error('UPDATE deals SET offer_id=-4 WHERE deal_id=-1','23514');
INSERT INTO messages(offer_id,sender_user_id,content) VALUES (-1,-1,'A'),(-1,-2,'B');
SELECT pg_temp.expect_error($q$INSERT INTO messages(offer_id,sender_user_id,content)
    VALUES(-1,-3,'invalid')$q$,'23514');
SELECT pg_temp.expect_error('INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating)
    VALUES(-1,-1,-2,5)','23514');
SELECT pg_temp.verify((SELECT count(*) FROM messages WHERE offer_id=-1)=2
    AND EXISTS(SELECT FROM offer_details WHERE offer_id=-2 AND deal_id IS NULL)
    AND EXISTS(SELECT FROM offer_details WHERE offer_id=-1 AND sender='p3_a' AND receiver='p3_b'
        AND deal_id=-1 AND deal_status='ShipmentPending' AND items::jsonb =
        '[{"id":-1,"title":"Camera","role":"Offered"},{"id":-2,"title":"Lens","role":"Requested"}]'),
    'offer parties, ordered items and optional deal');
UPDATE deals SET sender_tracking_code='A',receiver_tracking_code='B',status='InTransit' WHERE deal_id=-1;
UPDATE deals SET sender_received_at=now(),receiver_received_at=now(),status='Completed' WHERE deal_id=-1;
UPDATE listings SET status='Traded' WHERE listing_id IN (-1,-2);
SELECT pg_temp.expect_error('INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating)
    VALUES(-1,-3,-1,5)','23514');
SELECT pg_temp.expect_error('INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating)
    VALUES(-1,-1,-3,5)','23514');
INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating) VALUES (-1,-2,-1,4),(-1,-1,-2,5);
SELECT pg_temp.verify(EXISTS(SELECT FROM listing_details WHERE listing_id=-1 AND username='p3_a'
    AND status='Traded' AND images::jsonb='["first","second"]' AND rating_score=4.00)
    AND EXISTS(SELECT FROM listing_details WHERE listing_id=-3 AND images IS NULL AND rating_score IS NULL)
    AND EXISTS(SELECT FROM user_ratings WHERE user_id=-2 AND rating_score=5.00 AND review_count=1),
    'listing details and ratings');
RESET ROLE;
SELECT pg_temp.expect_error('UPDATE messages SET sender_user_id=-3 WHERE offer_id=-1','23514');
SELECT pg_temp.expect_error('UPDATE reviews SET reviewed_user_id=-3 WHERE deal_id=-1','23514');
SELECT pg_temp.expect_error('DELETE FROM listings WHERE listing_id=-1','23503');
SELECT pg_temp.expect_error('DELETE FROM deals WHERE deal_id=-1','23503');
SELECT pg_temp.expect_error('DELETE FROM offers WHERE offer_id=-1','23503');
SELECT pg_temp.verify((SELECT count(*) FROM reviews WHERE deal_id=-1)=2
    AND EXISTS(SELECT FROM listing_images WHERE listing_id=-1), 'history and dependent rows retained');
ROLLBACK TO trade;
SELECT pg_temp.verify(NOT EXISTS(SELECT FROM deals WHERE offer_id=-1)
    AND NOT EXISTS(SELECT FROM messages WHERE offer_id=-1)
    AND NOT EXISTS(SELECT FROM reviews WHERE deal_id=-1), 'trigger writes rolled back');

SAVEPOINT notices;
CALL public.notify_offer_parties(-1,'Test notice');
SELECT pg_temp.expect_error($q$CALL public.notify_offer_parties(-99,'missing')$q$,'P0002');
SELECT pg_temp.verify((SELECT array_agg(user_id ORDER BY user_id) FROM notifications
    WHERE offer_id=-1 AND content='Test notice')=ARRAY[-2,-1]::bigint[], 'exact recipients');
ROLLBACK TO notices;
SELECT pg_temp.verify(NOT EXISTS(SELECT FROM notifications WHERE offer_id=-1), 'notice rollback');

SAVEPOINT conflicts;
SELECT pg_temp.expect_error('CALL public.cancel_conflicting_offers(-3)','23514');
CALL public.cancel_conflicting_offers(-2);
CALL public.cancel_conflicting_offers(-2);
SELECT pg_temp.verify((SELECT array_agg(status::text ORDER BY offer_id DESC) FROM offers WHERE offer_id<0)
    =ARRAY['Accepted','Cancelled','Pending','Rejected']
    AND (SELECT array_agg(user_id ORDER BY user_id) FROM notifications WHERE offer_id=-2)
    =ARRAY[-3,-2]::bigint[], 'cancel only competing pending offers once');
UPDATE listings SET status='Removed' WHERE listing_id=-4;
CALL public.cancel_conflicting_offers(-4);
SELECT pg_temp.verify((SELECT status='Cancelled' FROM offers WHERE offer_id=-3)
    AND (SELECT count(*) FROM notifications WHERE offer_id=-3)=2, 'removal cancels pending offers');
ROLLBACK TO conflicts;
SELECT pg_temp.verify((SELECT count(*) FROM offers WHERE offer_id IN (-2,-3) AND status='Pending')=2
    AND NOT EXISTS(SELECT FROM notifications WHERE offer_id<0), 'cancellation rollback');
ROLLBACK;
\echo PASS Phase III
