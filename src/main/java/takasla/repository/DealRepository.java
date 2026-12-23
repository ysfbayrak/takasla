package takasla.repository;

import org.springframework.stereotype.Repository;
import takasla.dto.Report;
import takasla.dto.Review;
import takasla.model.DealRef;
import takasla.model.DealState;

@Repository
public class DealRepository {

  private final Sql db;

  DealRepository(Sql db) {
    this.db = db;
  }

  public long offer(long id) {
    return db.value(Long.class, "SELECT offer_id FROM deals WHERE deal_id=?", id);
  }

  public DealState lock(long id) {
    return db.one(DealState.class, "SELECT * FROM deals WHERE deal_id=? FOR UPDATE", id);
  }

  public void ship(long id, boolean sender, String value, String status) {
    db.update(
      sender
        ? "UPDATE deals SET sender_tracking_code=?,status=? WHERE deal_id=?"
        : "UPDATE deals SET receiver_tracking_code=?,status=? WHERE deal_id=?",
      value.strip(),
      status,
      id
    );
  }

  public void receive(long id, boolean sender, String status) {
    db.update(
      sender
        ? "UPDATE deals SET sender_received_at=now(),status=? WHERE deal_id=?"
        : "UPDATE deals SET receiver_received_at=now(),status=? WHERE deal_id=?",
      status,
      id
    );
  }

  public void cancel(long id) {
    db.update("UPDATE deals SET status='Cancelled' WHERE deal_id=?", id);
  }

  public void dispute(long id) {
    db.update("UPDATE deals SET status='Disputed' WHERE deal_id=?", id);
  }

  public String lockStatus(long id) {
    return db.value(String.class, "SELECT status FROM deals WHERE deal_id=? FOR UPDATE", id);
  }

  public void review(long id, long me, long other, Review r) {
    db.update(
      "INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating,comment) VALUES(?,?,?,?,?)",
      id,
      me,
      other,
      r.rating(),
      r.comment()
    );
  }

  public long listing(long id) {
    return db.value(Long.class, "SELECT listing_id FROM listings WHERE listing_id=?", id);
  }

  public void report(long me, Report r) {
    db.update(
      "INSERT INTO moderation_reports(reporter_user_id,listing_id,deal_id,reason) VALUES(?,?,?,?)",
      me,
      r.listing(),
      r.deal(),
      r.reason()
    );
  }

  public long lockReportListing(long reportId) {
    return db.value(
      Long.class,
      """
      SELECT listing_id FROM moderation_reports WHERE report_id=? AND status='Open'
      AND listing_id IS NOT NULL FOR UPDATE
      """,
      reportId
    );
  }

  public DealRef lockUnshipped(long listing) {
    return db.one(
      DealRef.class,
      """
      SELECT d.deal_id,d.offer_id FROM deals d JOIN offer_items i USING(offer_id)
      WHERE i.listing_id=? AND d.status='ShipmentPending' AND d.sender_tracking_code IS NULL
      AND d.receiver_tracking_code IS NULL FOR UPDATE OF d
      """,
      listing
    );
  }

  public void resolve(long reportId) {
    db.update("UPDATE moderation_reports SET status='Resolved' WHERE report_id=?", reportId);
  }

  public int suspend(long id, boolean suspended) {
    return db.update("UPDATE users SET is_suspended=? WHERE user_id=? AND role='User'", suspended, id);
  }

  public int closeReport(long id, String status) {
    return db.update(
      "UPDATE moderation_reports SET status=? WHERE report_id=? AND status='Open'",
      status,
      id
    );
  }

  public int resume(long id) {
    return db.update(
      """
      UPDATE deals SET status=CASE WHEN sender_tracking_code IS NOT NULL AND receiver_tracking_code IS NOT NULL
         THEN 'InTransit' ELSE 'ShipmentPending' END WHERE deal_id=? AND status='Disputed'
      """,
      id
    );
  }

  public void resolveForDeal(long id) {
    db.update("UPDATE moderation_reports SET status='Resolved' WHERE deal_id=? AND status='Open'", id);
  }
}
