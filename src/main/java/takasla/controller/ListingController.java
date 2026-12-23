package takasla.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import takasla.dto.Listing;
import takasla.dto.Views.ListingView;
import takasla.service.ListingService;
import takasla.service.Writes;

@RestController
@RequestMapping("/api")
public class ListingController {

  private final ListingService market;
  private final Writes writes;

  ListingController(ListingService market, Writes writes) {
    this.market = market;
    this.writes = writes;
  }

  @GetMapping("/catalog")
  List<ListingView> catalog(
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
  Map<String, Boolean> remove(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return writes.change(() -> market.remove(me, id, false));
  }

  @PutMapping("/favorites/{id}")
  Map<String, Boolean> add(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return writes.change(() -> market.favorite(me, id, true));
  }

  @DeleteMapping("/favorites/{id}")
  Map<String, Boolean> removeFavorite(@AuthenticationPrincipal Long me, @PathVariable long id) {
    return writes.change(() -> market.favorite(me, id, false));
  }
}
