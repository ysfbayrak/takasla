package takasla;

import static takasla.Problem.*;

import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.stereotype.Service;

record Delivery(String value) {}

record Review(@Min(1) @Max(5) int rating, @Size(max = 2000) String comment) {}

record Report(Long listing, Long deal, @NotBlank @Size(max = 2000) String reason) {}

@Service
class Deals {

  private final Sql db;
  private final Accounts accounts;
  private final Trades trades;
  private final Market market;

  Deals(Sql db, Accounts accounts, Trades trades, Market market) {
    this.db = db;
    this.accounts = accounts;
    this.trades = trades;
    this.market = market;
  }

  private long offer(long id) {
    return (long) db.one("SELECT offer_id FROM deals WHERE deal_id=?", id).get("offer_id");
  }

  void update(long me, long id, String action, String value) {
    long offer = offer(id);
    Parties parties = trades.parties(offer);
    boolean sender = me == parties.sender();
    parties.partner(me);
    accounts.lock(me);
    var deal = db.one("SELECT * FROM deals WHERE deal_id=? FOR UPDATE", id);
    String state = (String) deal.get("status");
    boolean first = deal.get("sender_tracking_code") != null;
    boolean second = deal.get("receiver_tracking_code") != null;
    String notice;
    switch (action) {
      case "ship" -> {
        valid(value != null && !value.isBlank() && value.length() <= 100);
        check(state.equals("ShipmentPending") && !(sender ? first : second), "Kargo kodu girilemez.");
        db.update(
          sender
            ? "UPDATE deals SET sender_tracking_code=?,status=? WHERE deal_id=?"
            : "UPDATE deals SET receiver_tracking_code=?,status=? WHERE deal_id=?",
          value.strip(),
          first || second ? "InTransit" : "ShipmentPending",
          id
        );
        notice = "Kargo takip kodu girildi.";
      }
      case "receive" -> {
        check(
          state.equals("InTransit") &&
            deal.get(sender ? "sender_received_at" : "receiver_received_at") == null,
          "Teslim onayı verilemez."
        );
        boolean done = deal.get(sender ? "receiver_received_at" : "sender_received_at") != null;
        db.update(
          sender
            ? "UPDATE deals SET sender_received_at=now(),status=? WHERE deal_id=?"
            : "UPDATE deals SET receiver_received_at=now(),status=? WHERE deal_id=?",
          done ? "Completed" : "InTransit",
          id
        );
        if (done) trades.changeListings(offer, "Traded");
        notice = done ? "Takas tamamlandı. Partnerinizi değerlendirin." : "Teslimat onaylandı.";
      }
      case "cancel" -> {
        check(state.equals("ShipmentPending") && !first && !second, "Kargodan sonra iptal edilemez.");
        db.update("UPDATE deals SET status='Cancelled' WHERE deal_id=?", id);
        trades.changeListings(offer, "Active");
        notice = "Takas iptal edildi.";
      }
      case "dispute" -> {
        check(
          (first || second) && (state.equals("ShipmentPending") || state.equals("InTransit")),
          "Uyuşmazlık açılamaz."
        );
        valid(value != null && !value.isBlank() && value.length() <= 2000);
        db.update("UPDATE deals SET status='Disputed' WHERE deal_id=?", id);
        report(me, new Report(null, id, value));
        notice = "Uyuşmazlık yöneticiye gönderildi.";
      }
      default -> throw missing();
    }
    market.notifyBoth(offer, notice);
  }

  void review(long me, long id, Review r) {
    accounts.lock(me);
    long other = trades.parties(offer(id)).partner(me);
    check(
      db.one("SELECT status FROM deals WHERE deal_id=? FOR UPDATE", id).get("status").equals("Completed"),
      "Takas henüz tamamlanmadı."
    );
    db.update(
      "INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating,comment) VALUES(?,?,?,?,?)",
      id,
      me,
      other,
      r.rating(),
      r.comment()
    );
  }

  void report(long me, Report r) {
    accounts.lock(me);
    valid((r.listing() == null) != (r.deal() == null));
    if (r.deal() != null) trades.parties(offer(r.deal())).partner(me);
    else db.one("SELECT listing_id FROM listings WHERE listing_id=?", r.listing());
    db.update(
      "INSERT INTO moderation_reports(reporter_user_id,listing_id,deal_id,reason) VALUES(?,?,?,?)",
      me,
      r.listing(),
      r.deal(),
      r.reason()
    );
  }

  private void removeBeforeShipment(long me, long reportId) {
    var report = db.one(
      """
      SELECT listing_id FROM moderation_reports WHERE report_id=? AND status='Open'
      AND listing_id IS NOT NULL FOR UPDATE
      """,
      reportId
    );
    long listing = (long) report.get("listing_id");
    var deal = db.one(
      """
      SELECT d.deal_id,d.offer_id FROM deals d JOIN offer_items i USING(offer_id)
      WHERE i.listing_id=? AND d.status='ShipmentPending' AND d.sender_tracking_code IS NULL
      AND d.receiver_tracking_code IS NULL FOR UPDATE OF d
      """,
      listing
    );
    long offer = (long) deal.get("offer_id");
    db.update("UPDATE deals SET status='Cancelled' WHERE deal_id=?", deal.get("deal_id"));
    trades.changeListings(offer, "Active");
    market.remove(me, listing, true);
    db.update("UPDATE moderation_reports SET status='Resolved' WHERE report_id=?", reportId);
    market.notifyBoth(offer, "Yönetici ilanı kaldırdı ve gönderim öncesinde takası iptal etti.");
  }

  void moderate(long me, long id, String action) {
    accounts.admin(me);
    switch (action) {
      case "suspend", "restore" -> {
        allow(id != me);
        check(
          db.update(
            "UPDATE users SET is_suspended=? WHERE user_id=? AND role='User'",
            action.equals("suspend"),
            id
          ) == 1,
          "Üye bulunamadı."
        );
      }
      case "resolve", "dismiss" -> {
        check(
          db.update(
            "UPDATE moderation_reports SET status=? WHERE report_id=? AND status='Open'",
            action.equals("resolve") ? "Resolved" : "Dismissed",
            id
          ) == 1,
          "Şikâyet açık değil."
        );
      }
      case "resume" -> {
        // Manual resolution resumes the last shipping step without inventing receipts.
        long offer = offer(id);
        check(
          db.update(
            """
            UPDATE deals SET status=CASE WHEN sender_tracking_code IS NOT NULL AND receiver_tracking_code IS NOT NULL
               THEN 'InTransit' ELSE 'ShipmentPending' END WHERE deal_id=? AND status='Disputed'
            """,
            id
          ) == 1,
          "Açık uyuşmazlık yok."
        );
        db.update("UPDATE moderation_reports SET status='Resolved' WHERE deal_id=? AND status='Open'", id);
        market.notifyBoth(offer, "Yönetici uyuşmazlığı çözdü. Takas devam ediyor.");
      }
      case "removeBeforeShipment" -> removeBeforeShipment(me, id);
      case "remove" -> market.remove(me, id, true);
      default -> throw missing();
    }
  }
}
