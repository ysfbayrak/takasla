package takasla;

import static takasla.Problem.*;

import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

@Repository
class Dashboard {

  private final Sql db;

  Dashboard(Sql db) {
    this.db = db;
  }

  Map<String, Object> profile(long id) {
    var user = db.one(
      "SELECT username,r.* FROM users JOIN user_ratings r USING(user_id) WHERE user_id=?",
      id
    );
    user.put(
      "reviews",
      db.rows(
        """
        SELECT u.username,r.rating,r.comment,r.created_at FROM reviews r JOIN users u ON u.user_id=r.reviewer_user_id
        WHERE reviewed_user_id=? ORDER BY r.review_id DESC
        """,
        id
      )
    );
    return user;
  }

  void markRead(long me) {
    db.update("UPDATE notifications SET read_at=now() WHERE user_id=? AND read_at IS NULL", me);
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Object load(long me) {
    var data = profile(me);
    var user = db.one("SELECT role,email,is_suspended FROM users WHERE user_id=?", me);
    allow(Boolean.FALSE.equals(user.get("is_suspended")));
    data.putAll(user);
    data.put("mine", db.rows(Market.LISTINGS + " WHERE l.user_id=? ORDER BY listing_id DESC", me));
    data.put("favorites", db.rows("SELECT listing_id FROM favorites WHERE user_id=?", me));
    data.put(
      "notifications",
      db.rows(
        "SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC,notification_id DESC",
        me
      )
    );
    data.put(
      "offers",
      db.rows(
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
      )
    );
    if ("Admin".equals(user.get("role"))) {
      data.put(
        "users",
        db.rows("SELECT user_id,username,is_suspended FROM users WHERE role='User' ORDER BY username")
      );
      data.put(
        "reports",
        db.rows(
          """
          SELECT m.*,u.username,l.title,l.status AS listing_status,l.user_id AS owner,
            EXISTS (SELECT FROM deals d JOIN offer_items i USING(offer_id)
                    WHERE i.listing_id=l.listing_id AND d.status='ShipmentPending'
                    AND d.sender_tracking_code IS NULL AND d.receiver_tracking_code IS NULL) AS removable
          FROM moderation_reports m JOIN users u ON m.reporter_user_id=u.user_id
          LEFT JOIN listings l USING(listing_id) WHERE m.status='Open' ORDER BY report_id
          """
        )
      );
      data.put(
        "disputes",
        db.rows(
          """
          SELECT deal_id, sender_user_id, receiver_user_id, sender_tracking_code, receiver_tracking_code
          FROM deals JOIN offers USING(offer_id) WHERE deals.status='Disputed'
          """
        )
      );
    }
    return data;
  }
}
