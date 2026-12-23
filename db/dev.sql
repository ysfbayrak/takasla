-- Development fixtures for a local database. Run once after V1 and V2.
-- Sample accounts use the password Takasla123!. kaan@takasla.test is suspended.

\set ON_ERROR_STOP on
BEGIN;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM users WHERE email LIKE '%@takasla.test') THEN
        RAISE EXCEPTION 'Sample data is already loaded.';
    END IF;
END $$;

-- Lookup helpers, dropped automatically at the end of the session
CREATE FUNCTION pg_temp.u(p_name text) RETURNS bigint LANGUAGE sql AS
$$ SELECT user_id FROM users WHERE username = p_name AND email LIKE '%@takasla.test' $$;

CREATE FUNCTION pg_temp.l(p_title text) RETURNS bigint LANGUAGE sql AS
$$ SELECT l.listing_id FROM listings l JOIN users u USING (user_id)
   WHERE l.title = p_title AND u.email LIKE '%@takasla.test' $$;

CREATE TEMP TABLE seed_offer (seed_key text PRIMARY KEY, offer_id bigint NOT NULL) ON COMMIT DROP;

CREATE FUNCTION pg_temp.o(p_key text) RETURNS bigint LANGUAGE sql AS
$$ SELECT offer_id FROM seed_offer WHERE seed_key = p_key $$;

CREATE FUNCTION pg_temp.d(p_key text) RETURNS bigint LANGUAGE sql AS
$$ SELECT d.deal_id FROM deals d JOIN seed_offer s USING (offer_id) WHERE s.seed_key = p_key $$;

-- ---------------------------------------------------------------------------
-- Users (password: Takasla123!)
-- ---------------------------------------------------------------------------
INSERT INTO users (username, email, password_hash, created_at, is_suspended, role) VALUES
('admin', 'admin@takasla.test', '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-01 09:00+03', FALSE, 'Admin'),
('deniz', 'deniz@takasla.test', '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-02 10:00+03', FALSE, 'User'),
('ekin',  'ekin@takasla.test',  '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-03 11:00+03', FALSE, 'User'),
('mert',  'mert@takasla.test',  '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-04 12:00+03', FALSE, 'User'),
('selin', 'selin@takasla.test', '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-05 13:00+03', FALSE, 'User'),
('kaan',  'kaan@takasla.test',  '$2a$10$a59o/4seipy8Q.CVp7tTSefe2pLFSXdlu8aLb0/920VJkMFUWfq3a', '2026-11-20 14:00+03', TRUE,  'User');

-- ---------------------------------------------------------------------------
-- Listings: every category, condition and listing status
-- ---------------------------------------------------------------------------
INSERT INTO listings (user_id, title, description, category, condition, status, created_at)
SELECT pg_temp.u(v.owner), v.title, v.description, v.category, v.condition, v.status, v.created_at::timestamptz
FROM (VALUES
 ('deniz', 'Record player',          'Two speeds and a new stylus.',                    'Electronics',   'Good',     'Traded',  '2026-11-10 10:00+03'),
 ('ekin',  'City bike',              'Medium frame with seven gears.',                  'Sports',        'Used',     'Traded',  '2026-11-10 12:00+03'),
 ('mert',  'History book set',       'Five hardcover volumes in good shape.',           'Books',         'Good',     'Traded',  '2026-11-11 09:00+03'),
 ('selin', 'Camping stove',          'Compact gas stove, used on two trips.',           'Hobbies',       'Like new', 'Traded',  '2026-11-11 15:00+03'),
 ('ekin',  'Film camera',            '35 mm film camera with a carrying case.',         'Hobbies',       'Good',     'Locked',  '2026-11-12 10:00+03'),
 ('mert',  'Mechanical keyboard',    'Brown switches, full size, USB-C cable.',         'Electronics',   'Like new', 'Locked',  '2026-11-12 18:00+03'),
 ('selin', 'Winter coat',            'Women''s size M, waterproof shell.',              'Clothing',      'Good',     'Locked',  '2026-11-14 11:00+03'),
 ('mert',  'Board game collection',  'Three strategy games, all pieces included.',      'Hobbies',       'Used',     'Locked',  '2026-11-14 20:00+03'),
 ('selin', 'Running shoes',          'Size 39, about 100 km of use.',                   'Clothing',      'Used',     'Locked',  '2026-11-15 08:00+03'),
 ('deniz', 'Coffee grinder',         'Manual burr grinder with adjustable settings.',  'Home & living', 'Good',     'Locked',  '2026-11-15 09:00+03'),
 ('deniz', 'Reading chair',          'Light green fabric with wooden legs.',            'Home & living', 'Like new', 'Active',  '2026-11-16 10:00+03'),
 ('deniz', 'Bluetooth speaker',      'Water resistant, 12 hours of battery life.',      'Electronics',   'Good',     'Active',  '2026-11-17 14:00+03'),
 ('mert',  'Tennis racket',          'Grip size 2 with a protective cover.',            'Sports',        'Good',     'Active',  '2026-11-18 16:00+03'),
 ('selin', 'Novel set',              'Six contemporary novels in English.',             'Books',         'Like new', 'Active',  '2026-11-19 19:00+03'),
 ('selin', 'Yoga mat',               '6 mm thick, still in its packaging.',             'Sports',        'New',      'Active',  '2026-11-20 07:30+03'),
 ('ekin',  'Desk lamp',              'Adjustable arm with a warm LED bulb.',            'Home & living', 'New',      'Active',  '2026-11-21 21:00+03'),
 ('ekin',  'Denim jacket',           'Men''s size L, classic blue.',                    'Clothing',      'Good',     'Active',  '2026-11-22 12:00+03'),
 ('mert',  'Houseplant set',         'Three small plants with ceramic pots.',           'Other',         'Good',     'Active',  '2026-11-23 10:00+03'),
 ('kaan',  'Replica designer watch', 'Looks exactly like the original.',                'Other',         'New',      'Removed', '2026-11-21 08:00+03')
) AS v(owner, title, description, category, condition, status, created_at);

INSERT INTO listing_images (listing_id, image_url, position)
SELECT l.listing_id,
       'https://picsum.photos/seed/takasla-' || l.listing_id || '-' || n || '/800/600',
       n
FROM listings l
JOIN users u USING (user_id)
CROSS JOIN generate_series(1, 2) AS n
WHERE u.email LIKE '%@takasla.test'
  AND (n = 1 OR l.category IN ('Electronics', 'Hobbies'));

-- ---------------------------------------------------------------------------
-- Offers: every offer status, multi-item offers and both cash directions
-- ---------------------------------------------------------------------------
WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('deniz'), pg_temp.u('ekin'), 150.00, 'Accepted', '2026-11-24 10:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'completed_1', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('mert'), pg_temp.u('selin'), 50.00, 'Accepted', '2026-11-25 11:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'completed_2', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('ekin'), pg_temp.u('mert'), 0.00, 'Accepted', '2026-12-01 14:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'in_transit', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('selin'), pg_temp.u('mert'), -100.00, 'Accepted', '2026-12-08 09:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'shipment_pending', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('selin'), pg_temp.u('deniz'), 0.00, 'Accepted', '2026-12-03 17:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'disputed', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('mert'), pg_temp.u('deniz'), 200.00, 'Pending', '2026-12-15 19:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'pending_multi', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('ekin'), pg_temp.u('selin'), 0.00, 'Pending', '2026-12-18 21:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'pending', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('deniz'), pg_temp.u('selin'), 0.00, 'Rejected', '2026-12-05 11:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'rejected', offer_id FROM o;

WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('selin'), pg_temp.u('ekin'), 0.00, 'Cancelled', '2026-12-06 13:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'cancelled_by_sender', offer_id FROM o;

-- Created as Pending, then cancelled by the stored procedure below
WITH o AS (INSERT INTO offers (sender_user_id, receiver_user_id, cash_difference, status, created_at)
           VALUES (pg_temp.u('deniz'), pg_temp.u('mert'), 300.00, 'Pending', '2026-11-30 10:00+03') RETURNING offer_id)
INSERT INTO seed_offer SELECT 'conflicting', offer_id FROM o;

INSERT INTO offer_items (offer_id, listing_id, role)
SELECT pg_temp.o(v.offer_key), pg_temp.l(v.title), v.role
FROM (VALUES
 ('completed_1',         'Record player',         'Offered'),
 ('completed_1',         'City bike',             'Requested'),
 ('completed_2',         'History book set',      'Offered'),
 ('completed_2',         'Camping stove',         'Requested'),
 ('in_transit',          'Film camera',           'Offered'),
 ('in_transit',          'Mechanical keyboard',   'Requested'),
 ('shipment_pending',    'Winter coat',           'Offered'),
 ('shipment_pending',    'Board game collection', 'Requested'),
 ('disputed',            'Running shoes',         'Offered'),
 ('disputed',            'Coffee grinder',        'Requested'),
 ('pending_multi',       'Tennis racket',         'Offered'),
 ('pending_multi',       'Houseplant set',        'Offered'),
 ('pending_multi',       'Reading chair',         'Requested'),
 ('pending_multi',       'Bluetooth speaker',     'Requested'),
 ('pending',             'Desk lamp',             'Offered'),
 ('pending',             'Novel set',             'Requested'),
 ('rejected',            'Bluetooth speaker',     'Offered'),
 ('rejected',            'Yoga mat',              'Requested'),
 ('cancelled_by_sender', 'Yoga mat',              'Offered'),
 ('cancelled_by_sender', 'Denim jacket',          'Requested'),
 ('conflicting',         'Reading chair',         'Offered'),
 ('conflicting',         'Mechanical keyboard',   'Requested')
) AS v(offer_key, title, role);

-- ---------------------------------------------------------------------------
-- Deals: every deal stage except Cancelled
-- (the deal_requires_acceptance trigger checks that each offer is Accepted)
-- ---------------------------------------------------------------------------
INSERT INTO deals (offer_id, sender_tracking_code, receiver_tracking_code,
                   sender_received_at, receiver_received_at, status, created_at)
SELECT pg_temp.o(v.offer_key), v.s_code, v.r_code,
       v.s_recv::timestamptz, v.r_recv::timestamptz, v.status, v.created_at::timestamptz
FROM (VALUES
 ('completed_1',      'YK1029384756',  'AR5647382910',  '2026-11-28 15:00+03', '2026-11-29 11:00+03', 'Completed',       '2026-11-24 18:00+03'),
 ('completed_2',      'MNG4455667788', 'PTT1122334455', '2026-11-30 10:00+03', '2026-11-30 16:00+03', 'Completed',       '2026-11-25 20:00+03'),
 ('in_transit',       'SRT9988776655', 'YK5566778899',  NULL,                  NULL,                  'InTransit',       '2026-12-02 09:00+03'),
 ('shipment_pending', NULL,            NULL,            NULL,                  NULL,                  'ShipmentPending', '2026-12-09 08:00+03'),
 ('disputed',         'AR1231231231',  'MNG3213213213', '2026-12-07 12:00+03', NULL,                  'Disputed',        '2026-12-04 10:00+03')
) AS v(offer_key, s_code, r_code, s_recv, r_recv, status, created_at);

-- The stored procedure cancels the pending offer that still contains a locked listing
CALL public.cancel_conflicting_offers(pg_temp.l('Mechanical keyboard'));

-- ---------------------------------------------------------------------------
-- Reviews: only for completed deals (checked by review_requires_completed_trade)
-- ---------------------------------------------------------------------------
INSERT INTO reviews (deal_id, reviewer_user_id, reviewed_user_id, rating, comment, created_at)
SELECT pg_temp.d(v.offer_key), pg_temp.u(v.reviewer), pg_temp.u(v.reviewed), v.rating, v.comment, v.created_at::timestamptz
FROM (VALUES
 ('completed_1', 'deniz', 'ekin',  5, 'The bike was exactly as described. Fast shipping.', '2026-11-30 10:00+03'),
 ('completed_1', 'ekin',  'deniz', 4, 'Great record player. Packaging could be better.',  '2026-11-30 12:00+03'),
 ('completed_2', 'mert',  'selin', 5, 'Friendly and quick to reply.',                      '2026-12-01 09:00+03'),
 ('completed_2', 'selin', 'mert',  3, 'Books arrived late but in good condition.',         '2026-12-01 18:00+03')
) AS v(offer_key, reviewer, reviewed, rating, comment, created_at);

-- ---------------------------------------------------------------------------
-- Messages (checked by message_requires_participant)
-- ---------------------------------------------------------------------------
INSERT INTO messages (offer_id, sender_user_id, content, sent_at)
SELECT pg_temp.o(v.offer_key), pg_temp.u(v.sender), v.content, v.sent_at::timestamptz
FROM (VALUES
 ('completed_1',   'deniz', 'Would you trade the bike for my record player and 150 TRY?', '2026-11-24 10:05+03'),
 ('completed_1',   'ekin',  'Does the stylus come with it?',                              '2026-11-24 11:20+03'),
 ('completed_1',   'deniz', 'Yes, it is new. I can ship tomorrow.',                       '2026-11-24 11:40+03'),
 ('in_transit',    'ekin',  'I sent the camera today.',                                   '2026-12-02 18:00+03'),
 ('in_transit',    'mert',  'Keyboard is on its way as well.',                            '2026-12-03 09:15+03'),
 ('disputed',      'deniz', 'The shoes have not arrived yet. Can you check the code?',    '2026-12-10 20:00+03'),
 ('disputed',      'selin', 'The carrier page says delivered. I opened a dispute.',       '2026-12-11 08:30+03'),
 ('pending_multi', 'mert',  'Racket and plants plus 200 TRY for the chair and speaker?', '2026-12-15 19:05+03'),
 ('pending_multi', 'deniz', 'Let me think about it until the weekend.',                   '2026-12-16 10:00+03'),
 ('pending',       'ekin',  'Is the novel set still available?',                          '2026-12-18 21:05+03')
) AS v(offer_key, sender, content, sent_at);

-- ---------------------------------------------------------------------------
-- Favorites (only Active listings of other users)
-- ---------------------------------------------------------------------------
INSERT INTO favorites (user_id, listing_id, added_at)
SELECT pg_temp.u(v.member), pg_temp.l(v.title), v.added_at::timestamptz
FROM (VALUES
 ('deniz', 'Novel set',      '2026-12-03 10:00+03'),
 ('deniz', 'Desk lamp',      '2026-12-04 10:00+03'),
 ('ekin',  'Novel set',      '2026-12-17 22:00+03'),
 ('mert',  'Reading chair',  '2026-12-14 12:00+03'),
 ('selin', 'Tennis racket',  '2026-12-12 18:00+03'),
 ('selin', 'Denim jacket',   '2026-12-13 09:00+03')
) AS v(member, title, added_at);

-- ---------------------------------------------------------------------------
-- Notifications (the stored procedure notifies both offer parties)
-- ---------------------------------------------------------------------------
CALL public.notify_offer_parties(pg_temp.o('completed_1'),      'Trade complete. Rate your trading partner.');
CALL public.notify_offer_parties(pg_temp.o('completed_2'),      'Trade complete. Rate your trading partner.');
CALL public.notify_offer_parties(pg_temp.o('in_transit'),       'Both tracking numbers were added.');
CALL public.notify_offer_parties(pg_temp.o('shipment_pending'), 'Offer accepted. Enter your tracking number.');
CALL public.notify_offer_parties(pg_temp.o('disputed'),         'An administrator will review the dispute.');
CALL public.notify_offer_parties(pg_temp.o('rejected'),         'The offer was rejected.');
CALL public.notify_offer_parties(pg_temp.o('cancelled_by_sender'), 'The offer was cancelled.');

INSERT INTO notifications (user_id, offer_id, content, created_at)
VALUES (pg_temp.u('deniz'), pg_temp.o('pending_multi'), 'New or updated offer', '2026-12-15 19:00+03'),
       (pg_temp.u('selin'), pg_temp.o('pending'),       'New or updated offer', '2026-12-18 21:00+03');

UPDATE notifications SET read_at = created_at + interval '1 hour'
WHERE offer_id IN (pg_temp.o('completed_1'), pg_temp.o('completed_2'));

-- ---------------------------------------------------------------------------
-- Moderation reports: each target type and each report status
-- ---------------------------------------------------------------------------
INSERT INTO moderation_reports (reporter_user_id, listing_id, deal_id, reason, status, created_at)
VALUES
 (pg_temp.u('mert'),  pg_temp.l('Replica designer watch'), NULL,                  'Counterfeit product.',                              'Resolved',  '2026-11-21 12:00+03'),
 (pg_temp.u('ekin'),  pg_temp.l('Houseplant set'),         NULL,                  'Live plants may not be allowed.',                   'Dismissed', '2026-11-24 09:00+03'),
 (pg_temp.u('deniz'), pg_temp.l('Yoga mat'),               NULL,                  'The photos look like stock images.',                'Open',      '2026-12-19 10:00+03'),
 (pg_temp.u('selin'), NULL,                                pg_temp.d('disputed'), 'Package marked delivered but the partner says it never arrived.', 'Open', '2026-12-11 08:35+03');

COMMIT;

-- Summary
SELECT 'users' AS table_name, COUNT(*) AS seed_rows FROM users WHERE email LIKE '%@takasla.test'
UNION ALL SELECT 'listings', COUNT(*) FROM listings l JOIN users u USING (user_id) WHERE u.email LIKE '%@takasla.test'
UNION ALL SELECT 'offers', COUNT(*) FROM offers o JOIN users u ON u.user_id = o.sender_user_id WHERE u.email LIKE '%@takasla.test'
UNION ALL SELECT 'deals', COUNT(*) FROM deals d JOIN offers o USING (offer_id) JOIN users u ON u.user_id = o.sender_user_id WHERE u.email LIKE '%@takasla.test'
UNION ALL SELECT 'reviews', COUNT(*) FROM reviews r JOIN users u ON u.user_id = r.reviewer_user_id WHERE u.email LIKE '%@takasla.test';