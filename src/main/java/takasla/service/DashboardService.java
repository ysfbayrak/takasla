package takasla.service;

import static takasla.exception.Problem.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import takasla.dto.Views.AdminData;
import takasla.dto.Views.Dashboard;
import takasla.dto.Views.Identity;
import takasla.dto.Views.Profile;
import takasla.repository.DashboardRepository;

@Service
public class DashboardService {

  private final DashboardRepository store;

  DashboardService(DashboardRepository store) {
    this.store = store;
  }

  public Profile profile(long id) {
    return new Profile(store.rating(id), store.reviews(id));
  }

  public void markRead(long me) {
    store.markRead(me);
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Dashboard load(long me) {
    Identity user = store.identity(me);
    allow(!user.isSuspended());
    AdminData admin = "Admin".equals(user.role())
      ? new AdminData(store.members(), store.reports(), store.disputes())
      : null;
    return new Dashboard(
      profile(me),
      user,
      store.mine(me),
      store.favorites(me),
      store.notifications(me),
      store.offers(me),
      admin
    );
  }
}
