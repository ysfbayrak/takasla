\getenv app_password APP_DB_PASSWORD
SELECT NOT EXISTS (SELECT FROM pg_roles WHERE rolname='takasla_app') AS create_role \gset
\if :create_role
CREATE ROLE takasla_app LOGIN PASSWORD :'app_password';
\endif
GRANT USAGE ON SCHEMA public TO takasla_app;
GRANT SELECT, INSERT, UPDATE ON users, listings, offers, deals, notifications, moderation_reports TO takasla_app;
GRANT SELECT, INSERT, DELETE ON listing_images, favorites, offer_items TO takasla_app;
GRANT SELECT, INSERT ON messages, reviews TO takasla_app;
GRANT SELECT ON user_ratings TO takasla_app;
GRANT INSERT ON sql_query_log TO takasla_app;
