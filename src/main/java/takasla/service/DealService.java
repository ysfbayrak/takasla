package takasla.service;

import static takasla.exception.Problem.*;

import org.springframework.stereotype.Service;
import takasla.dto.Report;
import takasla.dto.Review;
import takasla.model.Parties;
import takasla.repository.DealRepository;

@Service
public class DealService {

  private final DealRepository store;
  private final AccountService accounts;
  private final OfferService trades;
  private final ListingService market;

  DealService(DealRepository store, AccountService accounts, OfferService trades, ListingService market) {
    this.store = store;
    this.accounts = accounts;
    this.trades = trades;
    this.market = market;
  }

  private long offer(long id) {
    return store.offer(id);
  }

  public void update(long me, long id, String action, String value) {
    long offer = offer(id);
    Parties parties = trades.parties(offer);
    boolean sender = me == parties.sender();
    parties.partner(me);
    accounts.lock(me);
    var deal = store.lock(id);
    String state = deal.status();
    boolean first = deal.senderTrackingCode() != null;
    boolean second = deal.receiverTrackingCode() != null;
    String notice;
    switch (action) {
      case "ship" -> {
        valid(value != null && !value.isBlank() && value.length() <= 100);
        check(state.equals("ShipmentPending") && !(sender ? first : second), "You cannot add a tracking number at this stage.");
        store.ship(id, sender, value, first || second ? "InTransit" : "ShipmentPending");
        notice = "A tracking number was added.";
      }
      case "receive" -> {
        check(
          state.equals("InTransit") &&
            (sender ? deal.senderReceivedAt() : deal.receiverReceivedAt()) == null,
          "You cannot confirm receipt at this stage."
        );
        boolean done = (sender ? deal.receiverReceivedAt() : deal.senderReceivedAt()) != null;
        store.receive(id, sender, done ? "Completed" : "InTransit");
        if (done) trades.changeListings(offer, "Traded");
        notice = done ? "Trade complete. Rate your trading partner." : "Receipt confirmed.";
      }
      case "cancel" -> {
        check(state.equals("ShipmentPending") && !first && !second, "You cannot cancel a trade after shipment.");
        store.cancel(id);
        trades.changeListings(offer, "Active");
        notice = "Trade cancelled.";
      }
      case "dispute" -> {
        check(
          (first || second) && (state.equals("ShipmentPending") || state.equals("InTransit")),
          "You cannot open a dispute at this stage."
        );
        valid(value != null && !value.isBlank() && value.length() <= 2000);
        store.dispute(id);
        report(me, new Report(null, id, value));
        notice = "An administrator will review the dispute.";
      }
      default -> throw missing();
    }
    market.notifyBoth(offer, notice);
  }

  public void review(long me, long id, Review r) {
    accounts.lock(me);
    long other = trades.parties(offer(id)).partner(me);
    check(store.lockStatus(id).equals("Completed"), "The trade is not complete yet.");
    store.review(id, me, other, r);
  }

  public void report(long me, Report r) {
    accounts.lock(me);
    valid((r.listing() == null) != (r.deal() == null));
    if (r.deal() != null) trades.parties(offer(r.deal())).partner(me);
    else store.listing(r.listing());
    store.report(me, r);
  }

  private void removeBeforeShipment(long me, long reportId) {
    long listing = store.lockReportListing(reportId);
    var deal = store.lockUnshipped(listing);
    long offer = deal.offerId();
    store.cancel(deal.dealId());
    trades.changeListings(offer, "Active");
    market.remove(me, listing, true);
    store.resolve(reportId);
    market.notifyBoth(offer, "An administrator removed the listing and cancelled the trade before shipment.");
  }

  public void moderate(long me, long id, String action) {
    accounts.admin(me);
    switch (action) {
      case "suspend", "restore" -> {
        allow(id != me);
        check(store.suspend(id, action.equals("suspend")) == 1, "Member not found.");
      }
      case "resolve", "dismiss" -> {
        check(
          store.closeReport(id, action.equals("resolve") ? "Resolved" : "Dismissed") == 1,
          "This report is no longer open."
        );
      }
      case "resume" -> {
        // Manual resolution resumes the last shipping step without inventing receipts.
        long offer = offer(id);
        check(store.resume(id) == 1, "There is no open dispute.");
        store.resolveForDeal(id);
        market.notifyBoth(offer, "An administrator resolved the dispute. The trade has resumed.");
      }
      case "removeBeforeShipment" -> removeBeforeShipment(me, id);
      case "remove" -> market.remove(me, id, true);
      default -> throw missing();
    }
  }
}
