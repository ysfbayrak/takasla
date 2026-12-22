# Doğrulama

Önce README içindeki yerel derlemeyi tamamla. Maven, CoreTest sınıfını çalıştırır.
Testler katılımcıları, farklı anahtarları ve kilitlenme hatasında deneme sınırını denetler.

## PostgreSQL ve tarayıcı

Linux proje kökünde yalnızca yerel, ayrılmış bir PostgreSQL 17 test kümesi kullan.
psql, createdb, dropdb, curl, OpenSSL ve Python 3 gerekir.
PostgreSQL yönetici hesabı yerel bağlantı kurabilmelidir.
Test rolü yoksa betik rolü oluşturur. Mevcut rolün parolasını değiştirme.
PGPORT değerini yerel test sunucusuna göre ayarla.

```sh
set -a
. ./.env
set +a
export PGUSER=postgres
export PGPORT=5432
./tests/run.sh
```

Betik yalnızca kendi oluşturduğu test veritabanını kaldırır. Test rolü kalır.
Test başarısız olursa target/test-server.log dosyasını incele.
Tarayıcı testi için Playwright ve Chromium gerekir.

```sh
npm install --prefix target/browser --no-audit playwright@1.66.1
target/browser/node_modules/.bin/playwright install chromium
NODE_PATH="$PWD/target/browser/node_modules" BROWSER_TEST=1 ./tests/run.sh
```

| Senaryo | Beklenen sonuç |
|---|---|
| İki bağımsız kabul isteği aynı ilanı kullanır | Bir takas oluşur. Diğer teklif iptal edilir. |
| Gönderen başkasının ilanını sunar | Sunucu reddeder. |
| Gönderen kabul edilen teklifi değiştirir | Sunucu reddeder. |
| Katılımcı tamamlanmadan puan verir | Sunucu reddeder. |
| Üçüncü kullanıcı mesaj gönderir | Sunucu reddeder. |
| Geçici tetikleyici bildirim kaydını bozar | İşlem geri alınır. SQL günlüğü kalır. |
| Sahip kilitli ilanını kaldırır | Sunucu reddeder. |
| Katılımcı gönderimden sonra iptal ister | Sunucu reddeder. |

## İndeks deneyi

Test kümesinde mevcut bir veritabanına bağlan. Komut geçici deney şemasını işlem sonunda geri alır.

```sh
psql -X -d postgres -f db/tests/plans.sql
```

Sorgu planında seçilen indeks adını, satır sayısını ve yürütme süresini incele.
