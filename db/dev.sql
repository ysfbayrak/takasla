-- Optional development fixtures. No active credentials or elevated roles.
\set ON_ERROR_STOP on
BEGIN;
INSERT INTO users(username,email,password_hash) VALUES
('Deniz','deniz@example.invalid','!'),('Ekin','ekin@example.invalid','!');
INSERT INTO listings(user_id,title,description,category,condition)
SELECT u.user_id,p.title,p.description,p.category,p.condition
FROM (VALUES
('Deniz','Plak çalar','İki hız ayarı var. Pikap iğnesi yeni.','Elektronik','İyi'),
('Ekin','Şehir bisikleti','Orta boy kadro, yedi vites.','Spor','Kullanılmış'),
('Deniz','Okuma koltuğu','Açık yeşil kumaş, ahşap ayaklar.','Ev ve yaşam','Yeni gibi'),
('Ekin','Fotoğraf makinesi','35 mm analog makine. Kılıfıyla birlikte.','Hobi','İyi')
) p(name,title,description,category,condition) JOIN users u ON u.username=p.name;
COMMIT;
