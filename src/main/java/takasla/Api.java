package takasla;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

record Text(@NotBlank @Size(max = 2000) String content) {}

@RestController
@RequestMapping("/api")
class Api {

  private final Accounts accounts;
  private final Writes writes;
  private final Market market;
  private final Trades trades;
  private final Deals deals;
  private final Dashboard dashboard;

  Api(Accounts accounts, Writes writes, Market market, Trades trades, Deals deals, Dashboard dashboard) {
    this.accounts = accounts;
    this.writes = writes;
    this.market = market;
    this.trades = trades;
    this.deals = deals;
    this.dashboard = dashboard;
  }

  private Object change(Runnable action) {
    return writes.run(() -> {
      action.run();
      return Map.of("ok", true);
    });
  }

  @PostMapping("/register")
  Object register(@Valid @RequestBody Registration data) {
    return accounts.register(data);
  }

  @PostMapping("/login")
  Object login(@Valid @RequestBody LoginRequest data) {
    return accounts.login(data);
  }

  @GetMapping("/me")
  Object me(@AuthenticationPrincipal Long me) {
    return dashboard.load(me);
  }

  @GetMapping("/users/{id}")
  Object profile(@PathVariable long id) {
    return dashboard.profile(id);
  }

  @GetMapping("/catalog")
  Object catalog(
    @RequestParam(defaultValue = "") String q,
    @RequestParam(defaultValue = "") String category,
    @RequestParam(defaultValue = "") String condition
  ) {
    return market.search(q, category, condition);
  }

  @PostMapping({ "/listings", "/listings/{id}" })
  long save(
    @AuthenticationPrincipal Long me,
    @PathVariable(required = false) Long id,
    @Valid @RequestBody Listing data
  ) {
    return writes.run(() -> market.save(me, id, data));
  }

  @DeleteMapping("/listings/{id}")
  Object remove(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return change(() -> market.remove(me, id, false));
  }

  @PutMapping("/favorites/{id}")
  Object add(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return change(() -> market.favorite(me, id, true));
  }

  @DeleteMapping("/favorites/{id}")
  Object removeFavorite(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return change(() -> market.favorite(me, id, false));
  }

  @PostMapping({ "/offers", "/offers/{id}" })
  long propose(
    @AuthenticationPrincipal Long me,
    @PathVariable(required = false) Long id,
    @Valid @RequestBody Proposal data
  ) {
    return writes.run(() -> trades.propose(me, id, data));
  }

  @PostMapping("/offers/{id}/{action}")
  Object respond(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @PathVariable String action,
    @RequestParam String version
  ) {
    return change(() -> trades.respond(me, id, action, version));
  }

  @GetMapping("/offers/{id}/messages")
  Object messages(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return trades.messages(me, id);
  }

  @PostMapping("/offers/{id}/messages")
  Object message(@AuthenticationPrincipal Long me, @PathVariable long id, @Valid @RequestBody Text text) {
    return change(() -> trades.message(me, id, text.content()));
  }

  @PostMapping("/deals/{id}/{action}")
  Object update(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @PathVariable String action,
    @RequestBody Delivery data
  ) {
    return change(() -> deals.update(me, id, action, data.value()));
  }

  @PostMapping("/deals/{id}/review")
  Object review(@AuthenticationPrincipal Long me, @PathVariable long id, @Valid @RequestBody Review data) {
    return change(() -> deals.review(me, id, data));
  }

  @PostMapping("/reports")
  Object report(@AuthenticationPrincipal Long me, @Valid @RequestBody Report data) {
    return change(() -> deals.report(me, data));
  }

  @PostMapping("/admin/{id}/{action}")
  Object moderate(@AuthenticationPrincipal Long me, @PathVariable long id, @PathVariable String action) {
    return change(() -> deals.moderate(me, id, action));
  }

  @PostMapping("/read")
  Object read(@AuthenticationPrincipal Long me) {
    return change(() -> dashboard.markRead(me));
  }
}
