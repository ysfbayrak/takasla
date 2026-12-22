# Takasla

Takasla, ikinci el eşyalar için çok ürünlü takas uygulamasıdır.
React arayüzünü Spring Boot sunar. Spring JDBC, PostgreSQL sorgularını çalıştırır.
Kullanıcılar kargo ve nakit farkı işlemlerini platform dışında gerçekleştirir.

## Docker Compose ile çalıştırma

Linux üzerinde Docker Engine, Compose v2 ve OpenSSL gerekir. Komutları proje kökünde çalıştır.
Bu çalışma dizininde yerel `.env` hazırdır. Dosyayı paylaşma.

1. Yeni bir kopyada eksik değerleri oluştur. Komut mevcut parolaları korur.

```sh
(
  set -eu
  umask 077
  touch .env
  chmod 600 .env
  for key in POSTGRES_PASSWORD APP_DB_PASSWORD; do
    grep -q "^${key}=" .env || printf '%s=%s\n' "$key" "$(openssl rand -hex 24)" >> .env
  done
  grep -q '^JWT_SECRET=' .env || printf 'JWT_SECRET=%s\n' "$(openssl rand -base64 48)" >> .env
)
```

2. Yapılandırmayı kontrol et. Başarılı komut çıktı üretmez.

```sh
docker compose config -q
```

3. İlk kurulumda iki servisi başlat. Eski V1 veri birimin varsa önce aşağıdaki geçişi uygula.

```sh
docker compose up --build -d
```

4. [Takasla](http://localhost:8080) sayfasını aç. Boş veritabanında ilan listesi boş görünür.
5. İki farklı tarayıcı oturumunda birer hesap oluştur.
6. Her hesapla bir ilan yayınla.
7. Keşfet sayfasında diğer hesabın ilanına teklif ver.
8. Diğer oturumda Takaslarım sayfasından teklifi kabul et.
9. Her iki hesapta takip kodlarını gir.
10. Paketleri aldıktan sonra teslimatı onayla.
11. Takas partnerini değerlendir.

Arayüz verileri 20 saniyede bir yeniler. Takaslarım sayfasındaki Yenile düğmesi anında güncelleme başlatır.
İlk yüklemede hata görürsen `docker compose logs app db` çıktısını incele.
Çalışma sonunda `docker compose stop` komutunu kullan. Veri birimini silme.

### Mevcut V1 veritabanı

Önce yedek al. İlk kurulum betiği mevcut veri dizininde tekrar çalışmaz.
Eski POSTGRES_PASSWORD değerini koru. APP_DB_PASSWORD, mevcut takasla_app parolasıyla eşleşmelidir.

```sh
docker compose up -d --wait db
docker compose exec -T db psql -X -1 -v ON_ERROR_STOP=1 -U postgres -d takasla -f /setup/role.sql
docker compose up --build -d app
```

Bu işlem uygulama rolünü ve izinlerini hazırlar. V1 tablolarını yeniden oluşturmaz.

### Yönetici

Önce uygulamada kendi hesabını oluştur. Aşağıdaki örnek adresi doğruladığın hesap adresiyle değiştir.
Komut yalnızca yerel geliştirme ortamında yönetici yetkisi verir. Beklenen çıktı `UPDATE 1`.

```sh
docker compose exec -T db psql -U postgres -d takasla -v ON_ERROR_STOP=1 <<'SQL'
UPDATE users SET role='Admin' WHERE email='hesabim@example.org';
SQL
```

Sayfayı yenile. Yönetim bölümünde şikâyetleri, uyuşmazlıkları ve üyeleri incele.

### İsteğe bağlı geliştirme verisi

Sadece boş geliştirme ortamında bir kez çalıştır. Örnek hesapların kullanılabilir parolası yoktur.
Gerçek takas testi için kendi hesaplarını kullan.

```sh
docker compose exec -T db psql -U postgres -d takasla < db/dev.sql
```

## Yerel derleme

Java 21 geliştirme kiti, Maven 3.9 ve Node.js 22 gerekir.
Önce arayüzü derle. Maven arayüzü aynı JAR dosyasına ekler.

```sh
(cd web && npm ci && npm run build)
mvn clean package
```

Bağımsız PostgreSQL 17 ortamında boş bir takasla veritabanı kullan.
Şemayı ve rolü yalnızca ilk kurulumda yönetici hesabıyla oluştur.
Aşağıdaki komutlar yalnızca kendin oluşturduğun güvenilir .env dosyası içindir.

```sh
set -a
. ./.env
set +a
psql -X -1 -v ON_ERROR_STOP=1 -d takasla -f db/tests/setup.sql
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/takasla
export SPRING_DATASOURCE_USERNAME=takasla_app
export SPRING_DATASOURCE_PASSWORD="$APP_DB_PASSWORD"
SERVER_ADDRESS=127.0.0.1 java -jar target/takasla-1.0.0.jar
```

[Mimari](docs/ARCHITECTURE.md) · [Test planı](docs/TEST_PLAN.md) · [Sonuçlar](docs/TEST_RESULTS.md) · [Proje durumu](docs/PROGRESS.md)
