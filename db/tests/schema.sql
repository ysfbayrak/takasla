\set ON_ERROR_STOP on
-- Use a separate, empty test database. Identity sequences advance even on rollback.
BEGIN;
DO $$
BEGIN
    IF (SELECT count(*) FROM pg_tables WHERE schemaname = 'public') <> 12
       OR (SELECT count(*) FROM pg_index i JOIN pg_class c ON c.oid = i.indrelid
           WHERE c.relnamespace = 'public'::regnamespace AND NOT i.indisunique) <> 8
       OR (SELECT count(*) FROM information_schema.columns
           WHERE table_schema = 'public' AND is_identity = 'YES') <> 11 THEN
        RAISE EXCEPTION 'Unexpected schema object counts';
    END IF;
END $$;

CREATE FUNCTION pg_temp.expect_error(statement TEXT, expected TEXT) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
    EXECUTE statement;
    RAISE EXCEPTION 'Unexpected success: %', statement;
EXCEPTION WHEN OTHERS THEN
    IF SQLSTATE <> expected THEN RAISE; END IF;
END $$;

INSERT INTO users (username, email, password_hash) VALUES
    ('a', 'a@example.invalid', '!'), ('b', 'b@example.invalid', '!');
INSERT INTO listings (user_id, title, description, category, condition)
VALUES (1, 'Camera', 'A', 'Photo', 'Used'), (2, 'Lens', 'B', 'Photo', 'Used');
INSERT INTO listing_images (listing_id, image_url, position)
SELECT 1, 'https://example.invalid/' || n, n FROM generate_series(1,5) n;
INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status)
VALUES (1, 2, -20.50, 'Accepted'), (2, 1, 50, 'Accepted');
INSERT INTO offer_items (offer_id, listing_id, role) VALUES (1,1,'Offered'), (1,2,'Requested');
INSERT INTO deals (offer_id) VALUES (1), (2);

DO $$
BEGIN
    PERFORM pg_temp.expect_error('UPDATE users SET email = NULL', '23502');
    PERFORM pg_temp.expect_error('UPDATE users SET username = ''a'' WHERE user_id=2', '23505');
    PERFORM pg_temp.expect_error('UPDATE listings SET user_id = -1', '23503');
    PERFORM pg_temp.expect_error('UPDATE listings SET status = ''Deleted''', '23514');
    PERFORM pg_temp.expect_error('UPDATE listing_images SET position=6', '23514');
    PERFORM pg_temp.expect_error('UPDATE listing_images SET position=1 WHERE position=2', '23505');
    PERFORM pg_temp.expect_error('UPDATE offers SET receiver_user_id=sender_user_id', '23514');
    PERFORM pg_temp.expect_error('UPDATE offer_items SET listing_id=1 WHERE listing_id=2', '23505');
    PERFORM pg_temp.expect_error('INSERT INTO deals (offer_id) VALUES (1)', '23505');
    PERFORM pg_temp.expect_error('UPDATE deals SET status=''InTransit''', '23514');
    PERFORM pg_temp.expect_error('INSERT INTO moderation_reports (reporter_user_id, reason) VALUES (1,''x'')', '23514');
    PERFORM pg_temp.expect_error('INSERT INTO moderation_reports (reporter_user_id, listing_id, deal_id, reason) VALUES (1,1,1,''x'')', '23514');
    UPDATE deals SET sender_tracking_code='A';
    PERFORM pg_temp.expect_error('UPDATE deals SET status=''Cancelled''', '23514');
    UPDATE deals SET receiver_tracking_code='B', status='InTransit', sender_received_at=now();
    PERFORM pg_temp.expect_error('UPDATE deals SET status=''Completed''', '23514');
    UPDATE deals SET receiver_received_at=now(), status='Completed';
    INSERT INTO reviews (deal_id, reviewer_user_id, reviewed_user_id, rating)
    VALUES (1,1,2,4), (2,1,2,5);
    PERFORM pg_temp.expect_error('UPDATE reviews SET rating=0', '23514');
    PERFORM pg_temp.expect_error('UPDATE reviews SET rating=6', '23514');
    PERFORM pg_temp.expect_error('UPDATE reviews SET reviewed_user_id=1', '23514');
    PERFORM pg_temp.expect_error('UPDATE reviews SET deal_id=1 WHERE deal_id=2', '23505');
    IF NOT EXISTS (SELECT FROM user_ratings WHERE user_id=1 AND rating_score IS NULL AND review_count=0)
       OR NOT EXISTS (SELECT FROM user_ratings WHERE user_id=2 AND rating_score=4.50 AND review_count=2) THEN
        RAISE EXCEPTION 'Incorrect ratings';
    END IF;
END $$;
ROLLBACK;
