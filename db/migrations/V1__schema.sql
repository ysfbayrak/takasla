CREATE TABLE users (
    user_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
    role VARCHAR(15) NOT NULL DEFAULT 'User' CHECK (role IN ('User', 'Admin'))
);

CREATE TABLE listings (
    listing_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    condition VARCHAR(30) NOT NULL,
    status VARCHAR(15) NOT NULL DEFAULT 'Active'
        CHECK (status IN ('Active', 'Locked', 'Traded', 'Removed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE listing_images (
    image_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    listing_id BIGINT NOT NULL REFERENCES listings,
    image_url TEXT NOT NULL,
    position SMALLINT NOT NULL CHECK (position BETWEEN 1 AND 5),
    UNIQUE (listing_id, position)
);

CREATE TABLE offers (
    offer_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender_user_id BIGINT NOT NULL REFERENCES users,
    receiver_user_id BIGINT NOT NULL REFERENCES users,
    cash_difference NUMERIC(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(15) NOT NULL DEFAULT 'Pending'
        CHECK (status IN ('Pending', 'Accepted', 'Rejected', 'Cancelled')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (sender_user_id <> receiver_user_id)
);

CREATE TABLE offer_items (
    offer_item_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    offer_id BIGINT NOT NULL REFERENCES offers,
    listing_id BIGINT NOT NULL REFERENCES listings,
    role VARCHAR(10) NOT NULL CHECK (role IN ('Offered', 'Requested')),
    UNIQUE (offer_id, listing_id)
);

CREATE TABLE deals (
    deal_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    offer_id BIGINT NOT NULL UNIQUE REFERENCES offers,
    sender_tracking_code VARCHAR(100),
    receiver_tracking_code VARCHAR(100),
    sender_received_at TIMESTAMPTZ,
    receiver_received_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ShipmentPending'
        CHECK (status IN ('ShipmentPending', 'InTransit', 'Completed', 'Cancelled', 'Disputed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (status NOT IN ('InTransit', 'Completed') OR
           (sender_tracking_code IS NOT NULL AND receiver_tracking_code IS NOT NULL)),
    CHECK (status <> 'Completed' OR
           (sender_received_at IS NOT NULL AND receiver_received_at IS NOT NULL)),
    CHECK (status <> 'Cancelled' OR
           (sender_tracking_code IS NULL AND receiver_tracking_code IS NULL))
);

CREATE TABLE reviews (
    review_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    deal_id BIGINT NOT NULL REFERENCES deals,
    reviewer_user_id BIGINT NOT NULL REFERENCES users,
    reviewed_user_id BIGINT NOT NULL REFERENCES users,
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (deal_id, reviewer_user_id),
    CHECK (reviewer_user_id <> reviewed_user_id)
);

CREATE TABLE favorites (
    user_id BIGINT NOT NULL REFERENCES users,
    listing_id BIGINT NOT NULL REFERENCES listings,
    added_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, listing_id)
);

CREATE TABLE messages (
    message_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    offer_id BIGINT NOT NULL REFERENCES offers,
    sender_user_id BIGINT NOT NULL REFERENCES users,
    content TEXT NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notifications (
    notification_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users,
    offer_id BIGINT NOT NULL REFERENCES offers,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMPTZ
);

CREATE TABLE moderation_reports (
    report_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_user_id BIGINT NOT NULL REFERENCES users,
    listing_id BIGINT REFERENCES listings,
    deal_id BIGINT REFERENCES deals,
    reason TEXT NOT NULL,
    status VARCHAR(15) NOT NULL DEFAULT 'Open'
        CHECK (status IN ('Open', 'Resolved', 'Dismissed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (num_nonnulls(listing_id, deal_id) = 1)
);

CREATE TABLE sql_query_log (
    log_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sql_text TEXT NOT NULL,
    executed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX listings_filter_idx ON listings (category, status, condition);
CREATE INDEX offers_sender_idx ON offers (sender_user_id, status);
CREATE INDEX offers_receiver_idx ON offers (receiver_user_id, status);
CREATE INDEX offer_items_listing_idx ON offer_items (listing_id);
CREATE INDEX messages_thread_idx ON messages (offer_id, sent_at);
CREATE INDEX reviews_recipient_idx ON reviews (reviewed_user_id);
CREATE INDEX notifications_recipient_idx ON notifications (user_id, created_at);
CREATE INDEX moderation_reports_status_idx ON moderation_reports (status);

CREATE VIEW user_ratings AS
SELECT u.user_id, AVG(r.rating)::NUMERIC(3,2) AS rating_score,
       COUNT(r.review_id) AS review_count
FROM users u
LEFT JOIN reviews r ON r.reviewed_user_id = u.user_id
GROUP BY u.user_id;
