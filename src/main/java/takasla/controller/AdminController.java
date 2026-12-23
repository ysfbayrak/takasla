package takasla.controller;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import takasla.service.DealService;
import takasla.service.Writes;

@RestController
@RequestMapping("/api")
public class AdminController {

  private final DealService deals;
  private final Writes writes;

  AdminController(DealService deals, Writes writes) {
    this.deals = deals;
    this.writes = writes;
  }

  @PostMapping("/admin/{id}/{action}")
  Map<String, Boolean> moderate(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @PathVariable String action
  ) {
    return writes.change(() -> deals.moderate(me, id, action));
  }
}
