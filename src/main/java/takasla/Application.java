package takasla;

import java.sql.SQLException;
import java.util.function.Supplier;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@SpringBootApplication
public class Application {

  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}

@Component
class UnitOfWork {

  @Transactional
  public <T> T execute(Supplier<T> action) {
    return action.get();
  }
}

@Component
class Writes {

  private final UnitOfWork unit;

  Writes(UnitOfWork unit) {
    this.unit = unit;
  }

  // Retry outside the transactional proxy, after the failed transaction has rolled back.
  <T> T run(Supplier<T> action) {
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
