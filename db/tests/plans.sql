\set ON_ERROR_STOP on
BEGIN;
CREATE SCHEMA plan_fixture;
SET LOCAL search_path TO plan_fixture;
\ir ../migrations/V1__schema.sql
INSERT INTO users(username,email,password_hash)
SELECT 'usr'||n,n||'@example.invalid','!' FROM generate_series(1,1000) n;
INSERT INTO listings(user_id,title,description,category,condition,status)
SELECT (n-1)%1000+1,'Item '||n,'Demo','Group '||(n%100),'Used',
    CASE WHEN n<=20000 THEN 'Traded' ELSE 'Active' END FROM generate_series(1,30000) n;
INSERT INTO offers(sender_user_id,receiver_user_id,status)
SELECT (2*n-2)%1000+1,(2*n-1)%1000+1,'Accepted' FROM generate_series(1,10000) n;
INSERT INTO offer_items(offer_id,listing_id,role)
SELECT (n+1)/2,n,CASE WHEN n%2=1 THEN 'Offered' ELSE 'Requested' END FROM generate_series(1,20000) n;
INSERT INTO deals(offer_id,status,sender_tracking_code,receiver_tracking_code,sender_received_at,receiver_received_at)
SELECT offer_id,'Completed','s','r',now(),now() FROM offers;
INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating)
SELECT deal_id,sender_user_id,receiver_user_id,4 FROM deals JOIN offers USING(offer_id);
INSERT INTO messages(offer_id,sender_user_id,content)
SELECT offer_id,sender_user_id,'Hello' FROM offers;
INSERT INTO notifications(offer_id,user_id,content)
SELECT offer_id,receiver_user_id,'Accepted' FROM offers;
INSERT INTO moderation_reports(reporter_user_id,deal_id,reason,status)
SELECT sender_user_id,deal_id,'Test',CASE WHEN deal_id%500=0 THEN 'Open' ELSE 'Resolved' END
FROM deals JOIN offers USING(offer_id);
ANALYZE listings,offers,offer_items,messages,reviews,notifications,moderation_reports;
EXPLAIN ANALYZE SELECT * FROM listings WHERE category='Group 1' AND status='Active' AND condition='Used';
EXPLAIN ANALYZE SELECT * FROM offers WHERE sender_user_id=1 AND status='Accepted';
EXPLAIN ANALYZE SELECT * FROM offers WHERE receiver_user_id=2 AND status='Accepted';
EXPLAIN ANALYZE SELECT * FROM offer_items WHERE listing_id=1;
EXPLAIN ANALYZE SELECT * FROM messages WHERE offer_id=1 ORDER BY sent_at;
EXPLAIN ANALYZE SELECT * FROM reviews WHERE reviewed_user_id=2;
EXPLAIN ANALYZE SELECT * FROM notifications WHERE user_id=2 ORDER BY created_at DESC;
EXPLAIN ANALYZE SELECT * FROM moderation_reports WHERE status='Open';
ROLLBACK;
