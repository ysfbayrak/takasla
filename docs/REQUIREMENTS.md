# Takasla gereksinimleri

Çelişkilerde Phase 2 önceliklidir. Bölüm 3.1–3.4 ilk şemayı tanımlar.

- FR1, FR2, FR7 ve UC01–UC03 için kullanıcıları, ilanları, görselleri ve favorileri sakla.
- FR3–FR6 ve UC04–UC05 için çok ürünlü teklifleri, mesajları ve takasları sakla.
- FR8–FR9 ve UC06–UC07 için takip kodlarını, teslim onaylarını ve değerlendirmeleri sakla.
- FR10 ve UC08 için hesap durumunu, ilan durumunu ve şikâyetleri sakla.
- Bildirimlere ve uygulama sorgu kayıtlarına ayrı tablolar ayır.
- 12 tablo, 8 ikincil indeks ve bir puan görünümü oluştur.

Phase 1, standart yükte arama için iki saniye sınırı belirler. Yük tanımı henüz açık.

## Kabul kuralları

- FR1 ve UC01, güvenli giriş, diğer kullanıcıların profilleri, puanlar ve kişisel geçmiş gerektirir.
- FR2, FR7, UC02 ve UC03, en fazla beş görsel, ilan yönetimi, aktif ilan filtresi ve favoriler gerektirir.
- FR3, FR4, FR6, UC04 ve UC05, iki taraflı ürünler, işaretli nakit farkı ve özel mesajlar gerektirir.
- Alıcı teklif kabul veya ret işlemini yapabilir. Gönderen bekleyen teklifi düzenleyebilir veya iptal edebilir.
- FR5, kabul sırasında tek etkin takas, ilan kilitleri ve çakışan tekliflerin atomik iptalini gerektirir.
- FR8, FR9, UC06 ve UC07, iki takip kodu ve iki onay gerektirir. Her taraf bir kez 1–5 puan verebilir.
- FR10 ve UC08, ilan kaldırma ve hesap askıya alma yetkisini yöneticiye verir. İlan sahibi kendi aktif ilanını kaldırabilir.
- Phase 2, durum bildirimleri, tek hedefli şikâyetler ve zaman damgalı SQL kayıtları gerektirir.
