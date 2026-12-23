package takasla.controller;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import takasla.dto.Views.Dashboard;
import takasla.dto.Views.Profile;
import takasla.service.DashboardService;
import takasla.service.Writes;

@RestController
@RequestMapping("/api")
public class ProfileController {

  private final DashboardService dashboard;
  private final Writes writes;

  ProfileController(DashboardService dashboard, Writes writes) {
    this.dashboard = dashboard;
    this.writes = writes;
  }

  @GetMapping("/me")
  Dashboard me(@AuthenticationPrincipal Long me) {
    return dashboard.load(me);
  }

  @GetMapping("/users/{id}")
  Profile profile(@PathVariable long id) {
    return dashboard.profile(id);
  }

  @PostMapping("/read")
  Map<String, Boolean> read(@AuthenticationPrincipal Long me) {
    return writes.change(() -> dashboard.markRead(me));
  }
}
