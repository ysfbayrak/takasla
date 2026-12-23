package takasla.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import takasla.dto.Listing;
import takasla.dto.Views.ListingView;
import takasla.model.LegacyLabels;
import takasla.model.ListingState;

@Repository
public class ListingRepository {

  private final Sql db;

  ListingRepository(Sql db) {
    this.db = db;
  }

  static final String LISTINGS = "SELECT l.* FROM listing_details l ";

  public List<ListingView> search(String q, String category, String condition) {
    return db.rows(
      ListingView.class,
      LISTINGS +
        """
        WHERE l.status='Active' AND NOT l.is_suspended
        AND (?='' OR l.category IN (?,?)) AND (?='' OR l.condition IN (?,?))
        AND strpos(lower(l.title || ' ' || l.description),lower(?))>0
        ORDER BY l.listing_id DESC
        """,
      category,
      LegacyLabels.category(category),
      LegacyLabels.previousCategory(category),
      condition,
      LegacyLabels.condition(condition),
      LegacyLabels.previousCondition(condition),
      q.strip()
    );
  }

  public long create(long me, Listing l) {
    return db.id(
      "INSERT INTO listings(user_id,title,description,category,condition) VALUES(?,?,?,?,?) RETURNING listing_id",
      me,
      l.title().strip(),
      l.description(),
      l.category().strip(),
      l.condition().strip()
    );
  }

  public void edit(long id, Listing l) {
    db.update(
      "UPDATE listings SET title=?,description=?,category=?,condition=? WHERE listing_id=?",
      l.title().strip(),
      l.description(),
      l.category().strip(),
      l.condition().strip(),
      id
    );
  }

  public void clearImages(long id) {
    db.update("DELETE FROM listing_images WHERE listing_id=?", id);
  }

  public void image(long id, String url, int pos) {
    db.update("INSERT INTO listing_images(listing_id,image_url,position) VALUES(?,?,?)", id, url, pos);
  }

  public ListingState lock(long id) {
    return db.one(
      ListingState.class,
      "SELECT user_id,status,xmin::text AS version FROM listings WHERE listing_id=? FOR UPDATE",
      id
    );
  }

  public void remove(long id) {
    db.update("UPDATE listings SET status='Removed' WHERE listing_id=?", id);
  }

  public void cancelConflicts(long listing) {
    db.update("CALL public.cancel_conflicting_offers(?)", listing);
  }

  public void notifyBoth(long id, String text) {
    db.update("CALL public.notify_offer_parties(?, ?)", id, text);
  }

  public void favorite(long me, long id) {
    db.update("INSERT INTO favorites(user_id,listing_id) VALUES(?,?) ON CONFLICT DO NOTHING", me, id);
  }

  public void unfavorite(long me, long id) {
    db.update("DELETE FROM favorites WHERE user_id=? AND listing_id=?", me, id);
  }
}
