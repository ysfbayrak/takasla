-- Optional development fixtures. No active credentials or elevated roles.
\set ON_ERROR_STOP on
BEGIN;
INSERT INTO users(username,email,password_hash) VALUES
('Deniz','deniz@example.invalid','!'),('Ekin','ekin@example.invalid','!');
INSERT INTO listings(user_id,title,description,category,condition)
SELECT u.user_id,p.title,p.description,p.category,p.condition
FROM (VALUES
('Deniz','Record player','Two speeds and a new stylus.','Electronics','Good'),
('Ekin','City bike','Medium frame with seven gears.','Sports','Used'),
('Deniz','Reading chair','Light green fabric with wooden legs.','Home & living','Like new'),
('Ekin','Film camera','35 mm film camera with a carrying case.','Hobbies','Good')
) p(name,title,description,category,condition) JOIN users u ON u.username=p.name;
COMMIT;
