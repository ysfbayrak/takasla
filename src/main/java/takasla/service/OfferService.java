package takasla.service;

import static takasla.exception.Problem.*;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import takasla.dto.Proposal;
import takasla.dto.Views.Message;
import takasla.model.Parties;
import takasla.repository.OfferRepository;

@Service
public class OfferService {

  private final OfferRepository store;
  private final AccountService accounts;
  private final ListingService market;

  OfferService(OfferRepository store, AccountService accounts, ListingService market) {
    this.store = store;
    this.accounts = accounts;
    this.market = market;
  }

  public Parties parties(long id) {
    return store.parties(id);
  }

  private void pending(long id, String version) {
    var row = store.lock(id);
    check("Pending".equals(row.status()), "This offer is no longer pending.");
    check(row.version().equals(version), "The offer has changed. Refresh the page and review the offer again.");
  }

  private void validateItems(Parties p, List<Long> offered, List<Long> requested) {
    var items = new TreeSet<>(offered);
    items.addAll(requested);
    valid(!offered.isEmpty() && !requested.isEmpty() && items.size() == offered.size() + requested.size());
    for (long item : items)
      allow(market.lock(item).userId() == (offered.contains(item) ? p.sender() : p.receiver()));
  }

  public long propose(long me, Long id, Proposal data) {
    valid(me != data.receiver());
    Parties p = new Parties(me, data.receiver());
    if (id != null) allow(parties(id).equals(p));
    accounts.lock(me, p.receiver());
    validateItems(p, data.offered(), data.requested());
    if (id == null) {
      id = store.create(me, p, data);
    } else {
      pending(id, data.version());
      store.edit(id, data);
      store.clearItems(id);
    }
    for (long item : data.offered()) store.add(id, item, "Offered");
    for (long item : data.requested()) store.add(id, item, "Requested");
    store.notifyReceiver(p, id);
    return id;
  }

  public void respond(long me, long id, String action, String version) {
    Parties p = parties(id);
    allow(me == ("cancel".equals(action) ? p.sender() : p.receiver()));
    if (!action.equals("accept")) {
      valid(action.equals("cancel") || action.equals("reject"));
      accounts.lock(me);
      pending(id, version);
      boolean cancel = action.equals("cancel");
      store.close(id, cancel ? "Cancelled" : "Rejected");
      market.notifyBoth(id, cancel ? "Offer cancelled." : "Offer declined.");
      return;
    }
    // An edit must first acquire these same participant locks.
    accounts.lock(me, p.sender());
    var offered = new ArrayList<Long>();
    var requested = new ArrayList<Long>();
    for (var row : store.items(id))
      (row.role().equals("Offered") ? offered : requested).add(row.listingId());
    validateItems(p, offered, requested);
    pending(id, version);
    store.accept(id);
    store.createDeal(id);
    changeListings(id, "Locked");
    var items = new TreeSet<>(offered);
    items.addAll(requested);
    for (long item : items) market.cancelConflicts(item);
    market.notifyBoth(id, "Offer accepted. Enter your tracking number.");
  }

  public void changeListings(long offer, String status) {
    store.changeListings(offer, status);
  }

  public List<Message> messages(long me, long id) {
    parties(id).partner(me);
    return store.messages(id);
  }

  public void message(long me, long id, String text) {
    long other = parties(id).partner(me);
    accounts.lock(me, other);
    store.message(me, id, text);
    store.notifyMessage(other, id);
  }
}
