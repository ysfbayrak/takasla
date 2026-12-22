package takasla;

import static takasla.Problem.*;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;

record Proposal(
  long receiver,
  @NotEmpty List<@NotNull @Positive Long> offered,
  @NotEmpty List<@NotNull @Positive Long> requested,
  @NotNull @Digits(integer = 10, fraction = 2) BigDecimal cash,
  String version
) {}

record Parties(long sender, long receiver) {
  long partner(long me) {
    allow(me == sender || me == receiver);
    return me == sender ? receiver : sender;
  }
}

@Service
class Trades {

  private final Sql db;
  private final Accounts accounts;
  private final Market market;

  Trades(Sql db, Accounts accounts, Market market) {
    this.db = db;
    this.accounts = accounts;
    this.market = market;
  }

  Parties parties(long id) {
    var row = db.one("SELECT sender_user_id,receiver_user_id FROM offers WHERE offer_id=?", id);
    return new Parties((long) row.get("sender_user_id"), (long) row.get("receiver_user_id"));
  }

  private void pending(long id, String version) {
    var row = db.one("SELECT status,xmin::text AS version FROM offers WHERE offer_id=? FOR UPDATE", id);
    check("Pending".equals(row.get("status")), "Teklif artık beklemede değil.");
    check(row.get("version").equals(version), "Teklif değişti. Yenileyip tekrar inceleyin.");
  }

  private void validateItems(Parties p, List<Long> offered, List<Long> requested) {
    var items = new TreeSet<>(offered);
    items.addAll(requested);
    valid(!offered.isEmpty() && !requested.isEmpty() && items.size() == offered.size() + requested.size());
    for (long item : items)
      allow(
        market
          .lock(item)
          .get("user_id")
          .equals(offered.contains(item) ? p.sender() : p.receiver())
      );
  }

  long propose(long me, Long id, Proposal data) {
    valid(me != data.receiver());
    Parties p = new Parties(me, data.receiver());
    if (id != null) allow(parties(id).equals(p));
    accounts.lock(me, p.receiver());
    validateItems(p, data.offered(), data.requested());
    if (id == null) {
      id = db.id(
        "INSERT INTO offers(sender_user_id,receiver_user_id,cash_difference) VALUES(?,?,?) RETURNING offer_id",
        me,
        p.receiver(),
        data.cash()
      );
    } else {
      pending(id, data.version());
      db.update("UPDATE offers SET cash_difference=? WHERE offer_id=?", data.cash(), id);
      db.update("DELETE FROM offer_items WHERE offer_id=?", id);
    }
    for (long item : data.offered()) add(id, item, "Offered");
    for (long item : data.requested()) add(id, item, "Requested");
    db.update(
      "INSERT INTO notifications(user_id,offer_id,content) VALUES(?,?,'Yeni veya güncellenmiş teklif')",
      p.receiver(),
      id
    );
    return id;
  }

  private void add(long id, long item, String role) {
    db.update("INSERT INTO offer_items(offer_id,listing_id,role) VALUES(?,?,?)", id, item, role);
  }

  void respond(long me, long id, String action, String version) {
    Parties p = parties(id);
    allow(me == ("cancel".equals(action) ? p.sender() : p.receiver()));
    if (!action.equals("accept")) {
      valid(action.equals("cancel") || action.equals("reject"));
      accounts.lock(me);
      pending(id, version);
      boolean cancel = action.equals("cancel");
      db.update("UPDATE offers SET status=? WHERE offer_id=?", cancel ? "Cancelled" : "Rejected", id);
      market.notifyBoth(id, cancel ? "Teklif iptal edildi." : "Teklif reddedildi.");
      return;
    }
    // An edit must first acquire these same participant locks.
    accounts.lock(me, p.sender());
    var offered = new ArrayList<Long>();
    var requested = new ArrayList<Long>();
    for (var row : db.rows(
      "SELECT listing_id,role FROM offer_items WHERE offer_id=? ORDER BY listing_id",
      id
    ))
      (row.get("role").equals("Offered") ? offered : requested).add((long) row.get("listing_id"));
    validateItems(p, offered, requested);
    pending(id, version);
    db.update("UPDATE offers SET status='Accepted' WHERE offer_id=?", id);
    db.update("INSERT INTO deals(offer_id) VALUES(?)", id);
    changeListings(id, "Locked");
    var items = new TreeSet<>(offered);
    items.addAll(requested);
    for (long item : items) market.cancelConflicts(item);
    market.notifyBoth(id, "Teklif kabul edildi. Kargo bilgilerini girin.");
  }

  void changeListings(long offer, String status) {
    db.update(
      "UPDATE listings SET status=? WHERE listing_id IN (SELECT listing_id FROM offer_items WHERE offer_id=?)",
      status,
      offer
    );
  }

  Object messages(long me, long id) {
    parties(id).partner(me);
    return db.rows(
      "SELECT sender_user_id,content,sent_at FROM messages WHERE offer_id=? ORDER BY sent_at,message_id",
      id
    );
  }

  void message(long me, long id, String text) {
    long other = parties(id).partner(me);
    accounts.lock(me, other);
    db.update("INSERT INTO messages(offer_id,sender_user_id,content) VALUES(?,?,?)", id, me, text);
    db.update("INSERT INTO notifications(user_id,offer_id,content) VALUES(?,?,'Yeni mesaj')", other, id);
  }
}
