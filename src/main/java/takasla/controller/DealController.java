package takasla.controller;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import takasla.dto.Delivery;
import takasla.dto.Report;
import takasla.dto.Review;
import takasla.service.DealService;
import takasla.service.Writes;

@RestController
@RequestMapping("/api")
public class DealController {

  private final DealService deals;
  private final Writes writes;

  DealController(DealService deals, Writes writes) {
    this.deals = deals;
    this.writes = writes;
  }

  @PostMapping("/deals/{id}/{action}")
  Map<String, Boolean> update(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @PathVariable String action,
    @RequestBody Delivery data
  ) {
    return writes.change(() -> deals.update(me, id, action, data.value()));
  }

  @PostMapping("/deals/{id}/review")
  Map<String, Boolean> review(
    @AuthenticationPrincipal Long me,
    @PathVariable long id,
    @Valid @RequestBody Review data
  ) {
    return writes.change(() -> deals.review(me, id, data));
  }

  @PostMapping("/reports")
  Map<String, Boolean> report(@AuthenticationPrincipal Long me, @Valid @RequestBody Report data) {
    return writes.change(() -> deals.report(me, data));
  }
}
