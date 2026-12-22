# Bilinen sınırlar

- Localhost yanıt veriyor. Test oturumunun Docker soketine erişimi yok. Konteyner durumu ve veri birimi kalıcılığı doğrulama bekliyor.
- Katalog ve kullanıcı paneli sayfalama kullanmıyor. Büyük veri kümelerinde bellek, sorgu günlüğü ve ağ yükü artabilir.
- Standart kullanıcı yükünü henüz tanımlamadık. İki saniyelik arama hedefi açık kalıyor.
- Tarayıcı testleri Chromium ile sınırlı. Fiziksel telefon ve diğer tarayıcılar test bekliyor.
- JWT tarayıcı sekmesinin sessionStorage alanında durur. Çıkış işlemi sunucuda token iptali yapmaz.
- Yerel kurulum HTTPS sağlamaz. İnternete açık dağıtım ve üretim güvenlik incelemesi kapsam dışıdır.
- Görseller harici HTTPS adresleri kullanır. Uygulama dosya barındırmaz.
- Yönetici uyuşmazlıkta gönderim sürecini sürdürebilir. Kayıp paket için kalıcı kapatma kuralı raporlarda açık değildir.
- Otomatik teklif süresi ve sahte takip kodu yaptırımları Phase 1 içinde açık sorulardır.
