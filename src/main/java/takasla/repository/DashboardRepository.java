package takasla.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import takasla.dto.Views.Dispute;
import takasla.dto.Views.Favorite;
import takasla.dto.Views.Identity;
import takasla.dto.Views.ListingView;
import takasla.dto.Views.Member;
import takasla.dto.Views.Notification;
import takasla.dto.Views.OfferView;
import takasla.dto.Views.Rating;
import takasla.dto.Views.ReportView;
import takasla.dto.Views.ReviewView;

@Repository
public class DashboardRepository {

  private final Sql db;

  DashboardRepository(Sql db) {
    this.db = db;
  }

  public Rating rating(long id) {
    return db.one(
      Rating.class,
      "SELECT username,r.* FROM users JOIN user_ratings r USING(user_id) WHERE user_id=?",
      id
    );
  }

  public List<ReviewView> reviews(long id) {
    return db.rows(
      ReviewView.class,
      """
      SELECT u.username,r.rating,r.comment,r.created_at FROM reviews r JOIN users u ON u.user_id=r.reviewer_user_id
      WHERE reviewed_user_id=? ORDER BY r.review_id DESC
      """,
      id
    );
  }

  public void markRead(long me) {
    db.update("UPDATE notifications SET read_at=now() WHERE user_id=? AND read_at IS NULL", me);
  }

  public Identity identity(long me) {
    return db.one(Identity.class, "SELECT role,email,is_suspended FROM users WHERE user_id=?", me);
  }

  public List<ListingView> mine(long me) {
    return db.rows(
      ListingView.class,
      ListingRepository.LISTINGS + " WHERE l.user_id=? ORDER BY listing_id DESC",
      me
    );
  }

  public List<Favorite> favorites(long me) {
    return db.rows(Favorite.class, "SELECT listing_id FROM favorites WHERE user_id=?", me);
  }

  public List<Notification> notifications(long me) {
    return db.rows(
      Notification.class,
      "SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC,notification_id DESC",
      me
    );
  }

  public List<OfferView> offers(long me) {
    return db.rows(
      OfferView.class,
      """
      SELECT o.*,o.xmin::text AS version,s.username AS sender,r.username AS receiver,
          d.deal_id,d.status AS deal_status,d.sender_tracking_code,d.receiver_tracking_code,
          d.sender_received_at,d.receiver_received_at,v.rating,
          (SELECT json_agg(json_build_object('id',l.listing_id,'title',l.title,'role',i.role)
               ORDER BY i.offer_item_id)::text FROM offer_items i JOIN listings l USING(listing_id)
               WHERE i.offer_id=o.offer_id) items
      FROM offers o JOIN users s ON s.user_id=o.sender_user_id JOIN users r ON r.user_id=o.receiver_user_id
      LEFT JOIN deals d USING(offer_id) LEFT JOIN reviews v ON v.deal_id=d.deal_id AND v.reviewer_user_id=?
      WHERE o.sender_user_id=? OR o.receiver_user_id=? ORDER BY o.offer_id DESC
      """,
      me,
      me,
      me
    );
  }

  public List<Member> members() {
    return db.rows(
      Member.class,
      "SELECT user_id,username,is_suspended FROM users WHERE role='User' ORDER BY username"
    );
  }

  public List<ReportView> reports() {
    return db.rows(
      ReportView.class,
      """
      SELECT m.*,u.username,l.title,l.status AS listing_status,l.user_id AS owner,
        EXISTS (SELECT FROM deals d JOIN offer_items i USING(offer_id)
                WHERE i.listing_id=l.listing_id AND d.status='ShipmentPending'
                AND d.sender_tracking_code IS NULL AND d.receiver_tracking_code IS NULL) AS removable
      FROM moderation_reports m JOIN users u ON m.reporter_user_id=u.user_id
      LEFT JOIN listings l USING(listing_id) WHERE m.status='Open' ORDER BY report_id
      """
    );
  }

  public List<Dispute> disputes() {
    return db.rows(
      Dispute.class,
      """
      SELECT deal_id, sender_user_id, receiver_user_id, sender_tracking_code, receiver_tracking_code
      FROM deals JOIN offers USING(offer_id) WHERE deals.status='Disputed'
      """
    );
  }
}
