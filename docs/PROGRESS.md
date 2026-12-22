# Proje durumu

FR1–FR10 ve UC01–UC08 akışlarını React, Spring Boot ve PostgreSQL ile uyguladım.
Önceki backend içinden kimlik doğrulama ve doğrulama kurallarını uyarladım.
Yerel derleme, PostgreSQL testleri ve iki oturumlu tarayıcı testi geçti.

Kullanıcı localhost üzerinde arayüzü açtı. Ana sayfa ve katalog HTTP 200 döndürdü. Oturumsuz profil isteği HTTP 401 döndürdü.
Konteyner durumu, yeniden başlatma sonrası veri kalıcılığı ve standart yük altında arama performansı doğrulama bekliyor.
Önerilen deney, aynı veri kümesinde filtreli katalog sorgusunu indeksli ve indekssiz karşılaştırır.
Deneyden önce yükü, örnek sayısını, önbellek koşullarını ve başarı ölçütlerini birlikte belirleyelim.

[Gereksinimler](REQUIREMENTS.md) · [Mimari](ARCHITECTURE.md) · [Kararlar](DESIGN_DECISIONS.md) · [Sınırlamalar](KNOWN_LIMITATIONS.md) · [Teknik notlar](LEARNING_NOTES.md) · [Testler](TEST_RESULTS.md)
