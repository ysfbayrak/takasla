package takasla.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import takasla.dto.Proposal;
import takasla.dto.Text;
import takasla.dto.Views.Message;
import takasla.service.OfferService;
import takasla.service.Writes;

@RestController
@RequestMapping("/api")
public class OfferController {

  private final OfferService trades;
  private final Writes writes;

  OfferController(OfferService trades, Writes writes) {
    this.trades = trades;
    this.writes = writes;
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
  Map<String, Boolean> respond(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @PathVariable String action,
    @RequestParam String version
  ) {
    return writes.change(() -> trades.respond(me, id, action, version));
  }

  @GetMapping("/offers/{id}/messages")
  List<Message> messages(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return trades.messages(me, id);
  }

  @PostMapping("/offers/{id}/messages")
  Map<String, Boolean> message(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @Valid @RequestBody Text text
  ) {
    return writes.change(() -> trades.message(me, id, text.content()));
  }
}
