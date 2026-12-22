# Mimari

Tarayıcı → Spring Security → Api → Accounts / Market / Trades / Deals → Sql → PostgreSQL.

Spring Boot aynı sunucudan React dosyalarını ve /api uçlarını sunar.
Dashboard, profil ve takas geçmişi sorgularını birleştirir. Kullanıcı paneli tutarlı bir veritabanı anlık görüntüsü okur.

| Bileşen | Sorumluluk |
|---|---|
| web/src/main.jsx | Oturum, arama, ilanlar, favoriler, profil ve bildirimler |
| web/src/ui.jsx | İlan formları, görseller ve çok ürünlü teklif seçimi |
| web/src/Trade.jsx | Mesaj, kabul, kargo, değerlendirme ve yönetim |
| SecurityConfig, Accounts | BCrypt parola özeti, imzalı JSON Web Token (JWT), güncel rol ve askı kontrolü |
| Market | İlan sahipliği, görsel sırası, kaldırma ve çakışan teklifler |
| Trades | Teklif tarafları, ürünler, özel mesajlar ve atomik kabul |
| Deals | Teslimat, puan, şikâyet ve yönetici işlemleri |
| Writes, UnitOfWork | İşlem sınırı ve PostgreSQL 40P01 hatasında en fazla üç deneme |
| Sql | Parametreli JDBC erişimi ve bağımsız sorgu günlüğü |

## Teklif kabulü

1. Servis, alıcı kimliğini teklif taraflarıyla karşılaştırır.
2. Kullanıcı satırlarını kimlik sırasıyla kilitler. Askı durumunu denetler.
3. İlan satırlarını kimlik sırasıyla SELECT FOR UPDATE ile kilitler.
4. Sahiplik, uygunluk, teklif sürümü ve Pending durumunu doğrular.
5. Teklifi Accepted yapar. ShipmentPending takasını oluşturur.
6. İlanları Locked yapar. Çakışan Pending teklifleri iptal eder.
7. Bildirimleri kaydeder. Tek işlem bütün değişiklikleri birlikte onaylar.

Bir adım başarısız olursa PostgreSQL işlem değişikliklerini geri alır.
Sql, parametre değerlerini kaydetmeden sorgu şablonunu çalıştırma girişiminden hemen önce ayrı bağlantıda saklar.
Günlük başarısız girişimleri de içerir. Günlük ekleme sorgusu kendisini kaydetmez.

## Teslimat

İki kod InTransit durumunu açar. İki teslim onayı Completed durumunu açar.
Servis ilgili ilanları Traded yapar. user_ratings, alınan puanların ortalamasını hesaplar.
İlk gönderimden önce iptal, ilanları Active durumuna döndürür.
Gönderimden sonra Disputed durumu ilan kilitlerini korur. Yönetici çözümü onayladığında önceki gönderim adımı devam eder.
