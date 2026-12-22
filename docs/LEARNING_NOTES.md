# Teknik notlar

- CHECK tek satırdaki değerleri sınırlar. UNIQUE birden fazla satır arasında tekrarları önler.
- Görsel konumu 1–5 arasındadır. İlan ve konum çifti benzersizdir. Bu iki kural altıncı görseli engeller.
- LEFT JOIN, puansız kullanıcıları sonuçta tutar. COUNT(review_id) boş eşleşmeyi saymaz.
- ROLLBACK satır değişikliklerini geri alır. PostgreSQL kimlik dizileri ilerlemeye devam eder.

## Uygulama

- SELECT FOR UPDATE, işlem bitene kadar çakışan satır değişikliklerini bekletir. Servis bekleme sonrasında durumu yeniden doğrular.
- xmin, PostgreSQL satır sürümünü ayırt etmeye yarar. Uygulama eski ekran verisiyle yeni teklifi kabul etmeyi engeller.
- PostgreSQL 40P01 kodu kilitlenme döngüsünü belirtir. Writes, yeni denemeyi önceki işlem kapandıktan sonra başlatır.
- Ayrı bağlantı havuzu günlük kaydını iş işleminden ayırır. Bu seçim sorgu başına ek bir yazma işlemi gerektirir.

## Bilgi kontrolü

1. Teklif kimliğinin benzersiz olması aynı ilanın iki takasta yer almasını neden engellemez?
2. Kullanıcı satırlarını hangi sırayla kilitliyoruz? Sıra neden önemlidir?
3. Gönderici teklifi değiştirdikten sonra eski kabul isteği nasıl reddedilir?
4. SQL kaydı başarısız işlemden sonra nasıl kalır?
5. İki teslim onayını aynı anda alırsak hangi satır kilidi veri kaybını engeller?
