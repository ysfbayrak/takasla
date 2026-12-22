# Tasarım kararları

## Proje sorumlusunun kararları

- Phase 2, çelişkilerde Phase 1 gereksinimlerinin önüne geçer.
- Spring JDBC ve elle yazılan parametreli SQL kullan.
- Docker Compose ve sürümlü SQL dosyaları kullan. Mevcut veritabanlarında güncellemeleri elle uygula.
- secure_commerce-master.zip içindeki uyumlu kodları kullan.

## Uygulama seçimleri

- Java 21 ve Spring Boot 3.5.11 kullandım. Eski proje Java 17 ve Spring Boot 4.1.0 tanımlıyordu.
- Eski LoginRequest doğrulamasını, BCrypt kullanımını, JWT imzalama akışını ve hata eşlemelerini uyarladım.
- Giriş yolu /api/login oldu. Eski projedeki farklı güvenlik ve giriş yollarını taşımadım.
- JWT bir saat geçerlidir. Her istek kullanıcı rolünü ve askı durumunu veritabanından okur.
- PostgreSQL 17 üzerinde users.role tek değer taşır. Sepet, sipariş, Hibernate, sabit parolalar ve eski anahtarlar kapsam dışıdır.
- React dosyalarını aynı JAR içinde sunuyorum. Bu seçim ayrı bir web sunucusu gerektirmez.
- Tek para birimi Türk lirasıdır. Pozitif farkı gönderen, negatif farkı alıcı öder.
- Yönetici, şikâyet üzerine gönderilmemiş takası iptal ederek kilitli ilanı kaldırabilir.
- Gönderim sonrasında yönetici uyuşmazlığı çözerse süreç mevcut kodlarla devam eder. Sistem taraflar adına teslim onayı vermez.

## Şema yönetimi

Flyway otomatik sürüm takibi sağlar. Seçilen yöntemde geliştirici son uygulanan sürümü kaydeder.
V1 dosyasını değiştirme. Yeni sürümü ayrı SQL dosyasına yaz.
Yeni kurulumu desteklemek için db/init.sh ve db/tests/setup.sql dosyalarına yeni sürümü ekle.
Mevcut ortamı yedekle. Yeni sürümü psql -X -1 -v ON_ERROR_STOP=1 ile yalnızca bir kez uygula.
