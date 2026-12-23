package takasla.model;

import java.util.Map;

/** Read-only compatibility for system values stored by earlier releases. */
public final class LegacyLabels {

  private LegacyLabels() {}

  private static final Map<String, String> CATEGORY = Map.ofEntries(
    Map.entry("Elektronik", "Electronics"),
    Map.entry("Ev ve yaşam", "Home & living"),
    Map.entry("Kitap", "Books"),
    Map.entry("Spor", "Sports"),
    Map.entry("Giyim", "Clothing"),
    Map.entry("Hobi", "Hobbies"),
    Map.entry("Diğer", "Other")
  );

  public static String category(String value) {
    return CATEGORY.getOrDefault(value, value);
  }

  public static String previousCategory(String value) {
    return previous(CATEGORY, value);
  }

  private static final Map<String, String> CONDITION = Map.ofEntries(
    Map.entry("Yeni", "New"),
    Map.entry("Yeni gibi", "Like new"),
    Map.entry("İyi", "Good"),
    Map.entry("Kullanılmış", "Used")
  );

  public static String condition(String value) {
    return CONDITION.getOrDefault(value, value);
  }

  public static String previousCondition(String value) {
    return previous(CONDITION, value);
  }

  private static final Map<String, String> NOTICE = Map.ofEntries(
    Map.entry("Yeni veya güncellenmiş teklif", "New or updated offer"),
    Map.entry("Yeni mesaj", "New message"),
    Map.entry("Kargo takip kodu girildi.", "A tracking number was added."),
    Map.entry(
      "Takas tamamlandı. Partnerinizi değerlendirin.",
      "Trade complete. Rate your trading partner."
    ),
    Map.entry("Teslimat onaylandı.", "Receipt confirmed."),
    Map.entry("Takas iptal edildi.", "Trade cancelled."),
    Map.entry("Uyuşmazlık yöneticiye gönderildi.", "An administrator will review the dispute."),
    Map.entry(
      "Yönetici ilanı kaldırdı ve gönderim öncesinde takası iptal etti.",
      "An administrator removed the listing and cancelled the trade before shipment."
    ),
    Map.entry(
      "Yönetici uyuşmazlığı çözdü. Takas devam ediyor.",
      "An administrator resolved the dispute. The trade has resumed."
    ),
    Map.entry("Teklif iptal edildi.", "Offer cancelled."),
    Map.entry("Teklif reddedildi.", "Offer declined."),
    Map.entry(
      "Teklif kabul edildi. Kargo bilgilerini girin.",
      "Offer accepted. Enter your tracking number."
    ),
    Map.entry(
      "İlan artık uygun olmadığı için teklif iptal edildi.",
      "The listing is no longer available. The offer was cancelled."
    )
  );

  public static String notice(String value) {
    return NOTICE.getOrDefault(value, value);
  }

  private static String previous(Map<String, String> labels, String value) {
    for (var entry : labels.entrySet()) {
      if (entry.getValue().equals(value)) return entry.getKey();
    }
    return value;
  }
}
