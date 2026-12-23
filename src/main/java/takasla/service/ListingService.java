package takasla.service;

import static takasla.exception.Problem.*;

import java.net.URI;
import java.util.List;
import org.springframework.stereotype.Service;
import takasla.dto.Listing;
import takasla.dto.Views.ListingView;
import takasla.exception.Problem;
import takasla.model.ListingState;
import takasla.repository.ListingRepository;

@Service
public class ListingService {

  private final ListingRepository store;
  private final AccountService accounts;

  ListingService(ListingRepository store, AccountService accounts) {
    this.store = store;
    this.accounts = accounts;
  }

  public List<ListingView> search(String q, String category, String condition) {
    return store.search(q, category, condition);
  }

  public long save(long me, Long id, Listing l) {
    for (String url : l.images()) {
      try {
        URI uri = URI.create(url);
        valid("https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null);
      } catch (IllegalArgumentException e) {
        throw new Problem(400, "Invalid image URL.");
      }
    }
    accounts.lock(me);
    if (id == null) {
      id = store.create(me, l);
    } else {
      var row = lock(id);
      allow(row.userId() == me);
      check(row.version().equals(l.version()), "The listing has changed. Refresh the page.");
      store.edit(id, l);
      store.clearImages(id);
    }
    int pos = 0;
    for (String url : l.images()) store.image(id, url, ++pos);
    return id;
  }

  ListingState lock(long id) {
    var row = store.lock(id);
    check("Active".equals(row.status()), "This listing is no longer active.");
    return row;
  }

  public void remove(long me, long id, boolean admin) {
    if (admin) accounts.admin(me);
    else accounts.lock(me);
    var row = lock(id);
    allow(admin || row.userId() == me);
    store.remove(id);
    cancelConflicts(id);
  }

  public void cancelConflicts(long listing) {
    var conflicts = store.pendingOffers(listing);
    for (long id : conflicts) {
      store.cancel(id);
      notifyBoth(id, "The listing is no longer available. The offer was cancelled.");
    }
  }

  public void notifyBoth(long id, String text) {
    store.notifyBoth(id, text);
  }

  public void favorite(long me, long id, boolean add) {
    accounts.lock(me);
    if (add) {
      lock(id);
      store.favorite(me, id);
    } else store.unfavorite(me, id);
  }
}
