package takasla.service;

import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UnitOfWork {

  @Transactional
  public <T> T execute(Supplier<T> action) {
    return action.get();
  }
}
