package takasla.service;

import java.sql.SQLException;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

@Component
public class Writes {

  private final UnitOfWork unit;

  public Writes(UnitOfWork unit) {
    this.unit = unit;
  }

  public Map<String, Boolean> change(Runnable action) {
    return run(() -> {
      action.run();
      return Map.of("ok", true);
    });
  }

  // Retry outside the transactional proxy, after the failed transaction has rolled back.
  public <T> T run(Supplier<T> action) {
    for (int attempt = 1; ; attempt++) {
      try {
        return unit.execute(action);
      } catch (DataAccessException e) {
        if (
          attempt >= 3 ||
          !(e.getMostSpecificCause() instanceof SQLException sql) ||
          !"40P01".equals(sql.getSQLState())
        ) throw e;
      }
    }
  }
}
