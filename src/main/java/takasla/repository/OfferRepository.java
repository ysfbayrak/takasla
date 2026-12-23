package takasla.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import takasla.dto.Proposal;
import takasla.dto.Views.Message;
import takasla.model.OfferItem;
import takasla.model.OfferState;
import takasla.model.Parties;

@Repository
public class OfferRepository {

  private final Sql db;

  OfferRepository(Sql db) {
    this.db = db;
  }

  public Parties parties(long id) {
    return db.one(
      Parties.class,
      "SELECT sender_user_id AS sender,receiver_user_id AS receiver FROM offers WHERE offer_id=?",
      id
    );
  }

  public OfferState lock(long id) {
    return db.one(
      OfferState.class,
      "SELECT status,xmin::text AS version FROM offers WHERE offer_id=? FOR UPDATE",
      id
    );
  }

  public long create(long me, Parties p, Proposal data) {
    return db.id(
      "INSERT INTO offers(sender_user_id,receiver_user_id,cash_difference) VALUES(?,?,?) RETURNING offer_id",
      me,
      p.receiver(),
      data.cash()
    );
  }

  public void edit(long id, Proposal data) {
    db.update("UPDATE offers SET cash_difference=? WHERE offer_id=?", data.cash(), id);
  }

  public void clearItems(long id) {
    db.update("DELETE FROM offer_items WHERE offer_id=?", id);
  }

  public void notifyReceiver(Parties p, long id) {
    db.update(
      "INSERT INTO notifications(user_id,offer_id,content) VALUES(?,?,'New or updated offer')",
      p.receiver(),
      id
    );
  }

  public void add(long id, long item, String role) {
    db.update("INSERT INTO offer_items(offer_id,listing_id,role) VALUES(?,?,?)", id, item, role);
  }

  public void close(long id, String status) {
    db.update("UPDATE offers SET status=? WHERE offer_id=?", status, id);
  }

  public List<OfferItem> items(long id) {
    return db.rows(
      OfferItem.class,
      "SELECT listing_id,role FROM offer_items WHERE offer_id=? ORDER BY listing_id",
      id
    );
  }

  public void accept(long id) {
    db.update("UPDATE offers SET status='Accepted' WHERE offer_id=?", id);
  }

  public void createDeal(long id) {
    db.update("INSERT INTO deals(offer_id) VALUES(?)", id);
  }

  public void changeListings(long offer, String status) {
    db.update(
      "UPDATE listings SET status=? WHERE listing_id IN (SELECT listing_id FROM offer_items WHERE offer_id=?)",
      status,
      offer
    );
  }

  public List<Message> messages(long id) {
    return db.rows(
      Message.class,
      "SELECT sender_user_id,content,sent_at FROM messages WHERE offer_id=? ORDER BY sent_at,message_id",
      id
    );
  }

  public void message(long me, long id, String text) {
    db.update("INSERT INTO messages(offer_id,sender_user_id,content) VALUES(?,?,?)", id, me, text);
  }

  public void notifyMessage(long other, long id) {
    db.update("INSERT INTO notifications(user_id,offer_id,content) VALUES(?,?,'New message')", other, id);
  }
}
