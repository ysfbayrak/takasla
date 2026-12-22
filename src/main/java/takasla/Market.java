package takasla;

import static takasla.Problem.*;

import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;

record Listing(
  @NotBlank @Size(max = 150) String title,
  @NotBlank @Size(max = 5000) String description,
  @NotBlank @Size(max = 80) String category,
  @NotBlank @Size(max = 30) String condition,
  @NotNull @Size(max = 5) List<@NotBlank @Size(max = 2048) String> images,
  String version
) {}

@Service
class Market {

  private final Sql db;
  private final Accounts accounts;

  Market(Sql db, Accounts accounts) {
    this.db = db;
    this.accounts = accounts;
  }

  static final String LISTINGS = """
  SELECT l.*, l.xmin::text AS version, u.username, r.rating_score,
    (SELECT json_agg(i.image_url ORDER BY i.position)::text FROM listing_images i WHERE i.listing_id=l.listing_id) images
  FROM listings l JOIN users u USING(user_id) JOIN user_ratings r USING(user_id)
  """;

  Object search(String q, String category, String condition) {
    return db.rows(
      LISTINGS +
        """
        WHERE l.status='Active' AND NOT u.is_suspended
        AND (?='' OR l.category=?) AND (?='' OR l.condition=?)
        AND strpos(lower(l.title || ' ' || l.description),lower(?))>0
        ORDER BY l.listing_id DESC
        """,
      category,
      category,
      condition,
      condition,
      q.strip()
    );
  }

  long save(long me, Long id, Listing l) {
    for (String url : l.images()) {
      try {
        URI uri = URI.create(url);
        valid("https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null);
      } catch (IllegalArgumentException e) {
        throw new Problem(400, "Görsel adresi geçersiz.");
      }
    }
    accounts.lock(me);
    if (id == null) {
      id = db.id(
        "INSERT INTO listings(user_id,title,description,category,condition) VALUES(?,?,?,?,?) RETURNING listing_id",
        me,
        l.title().strip(),
        l.description(),
        l.category().strip(),
        l.condition().strip()
      );
    } else {
      var row = lock(id);
      allow(row.get("user_id").equals(me));
      check(row.get("version").equals(l.version()), "İlan değişti. Sayfayı yenileyin.");
      db.update(
        "UPDATE listings SET title=?,description=?,category=?,condition=? WHERE listing_id=?",
        l.title().strip(),
        l.description(),
        l.category().strip(),
        l.condition().strip(),
        id
      );
      db.update("DELETE FROM listing_images WHERE listing_id=?", id);
    }
    int pos = 0;
    for (String url : l.images())
      db.update("INSERT INTO listing_images(listing_id,image_url,position) VALUES(?,?,?)", id, url, ++pos);
    return id;
  }

  Map<String, Object> lock(long id) {
    var row = db.one(
      "SELECT user_id,status,xmin::text AS version FROM listings WHERE listing_id=? FOR UPDATE",
      id
    );
    check("Active".equals(row.get("status")), "İlan artık aktif değil.");
    return row;
  }

  void remove(long me, long id, boolean admin) {
    if (admin) accounts.admin(me);
    else accounts.lock(me);
    var row = lock(id);
    allow(admin || row.get("user_id").equals(me));
    db.update("UPDATE listings SET status='Removed' WHERE listing_id=?", id);
    cancelConflicts(id);
  }

  void cancelConflicts(long listing) {
    var conflicts = db.rows(
      """
      SELECT o.offer_id FROM offers o JOIN offer_items i USING(offer_id)
      WHERE i.listing_id=? AND o.status='Pending' ORDER BY o.offer_id FOR UPDATE OF o
      """,
      listing
    );
    for (var row : conflicts) {
      long id = (long) row.get("offer_id");
      db.update("UPDATE offers SET status='Cancelled' WHERE offer_id=?", id);
      notifyBoth(id, "İlan artık uygun olmadığı için teklif iptal edildi.");
    }
  }

  void notifyBoth(long id, String text) {
    db.update(
      """
      INSERT INTO notifications(user_id,offer_id,content)
      SELECT unnest(ARRAY[sender_user_id,receiver_user_id]),offer_id,? FROM offers WHERE offer_id=?
      """,
      text,
      id
    );
  }

  void favorite(long me, long id, boolean add) {
    accounts.lock(me);
    if (add) {
      lock(id);
      db.update("INSERT INTO favorites(user_id,listing_id) VALUES(?,?) ON CONFLICT DO NOTHING", me, id);
    } else db.update("DELETE FROM favorites WHERE user_id=? AND listing_id=?", me, id);
  }
}
