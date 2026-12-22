# Test sonuçları

22 Aralık 2026. Yerel Debian 13, Java 21, Maven 3.9.9, Node.js 22.14.0 ve PostgreSQL 17.12.

| Test | Gözlem |
|---|---|
| V1 ve db/tests/schema.sql | 12 tablo, 11 otomatik kimlik, 8 ikincil indeks, user_ratings. PostgreSQL 18 hatalı işlemi beklenen hata kodlarıyla reddetti. |
| Puan görünümü | 4 ve 5 puan için 4,50 ve iki kayıt. Puansız kullanıcı için NULL ve sıfır kayıt. |
| npm run build ve mvn clean package | React derlendi. Maven çalıştırılabilir JAR üretti. Üç birim testi geçti. |
| Phase 2 sayfa 15 | Sekiz senaryo geçti. İki eş zamanlı HTTP isteği tek takas oluşturdu. |
| Hata enjeksiyonu | Bildirim tetikleyicisi hatasında teklif, takas ve ilan değişiklikleri geri alındı. Günlükte sorgu kaldı. |
| Ek entegrasyon | Dört ürünlü teklif, düzenleme çakışması, red, iptal, şikâyet, yönetici müdahalesi, askıya alma ve profil puanı geçti. |
| Playwright ve Chromium 147 | İki oturumda kayıt, ilan, teklif, kabul, kargo kodları, teslim ve puanlama geçti. Mobil görünüm 390 × 844 piksel kullandı. |
| tests/run.sh | Ayrı veritabanında şema, entegrasyon ve tarayıcı testleri geçti. Betik test veritabanını kaldırdı. |
| Compose 2.26.1 | config -q başarılı. up --build -d --wait, Docker Engine soketine bağlanamadı. |
| Kullanıcının başlatmasından sonra 127.0.0.1:8080 | GET / → 200 HTML. GET /api/catalog → 200 JSON. Oturumsuz GET /api/me → 401. |
| Docker Compose durum kontrolü | Test oturumu Docker soketine erişemedi. Servisleri yeniden başlatmadım. |

## İndeks gözlemi

db/tests/plans.sql, 30.000 ilan ve 10.000 takas oluşturdu. Sekiz seçici sorgunun her biri hedef indeksi kullandı.
Tek çalıştırmada ölçtüğüm PostgreSQL yürütme süreleri 0,008–0,095 ms arasındaydı.
Bu süreler ağ, arayüz veya eş zamanlı kullanıcı yükünü içermez.
İndeks olmadan karşılaştırma yapmadım. Hızlanma oranı veya iki saniyelik kabul hedefi hakkında sonuç çıkarmadım.
