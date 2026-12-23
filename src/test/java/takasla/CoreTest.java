package takasla;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.JwtException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import takasla.exception.Problem;
import takasla.model.Parties;
import takasla.security.JwtUtils;
import takasla.service.UnitOfWork;
import takasla.service.Writes;

class CoreTest {

  @Test
  void onlyCounterpartyCanBeReviewed() {
    var parties = new Parties(1, 2);
    assertEquals(2, parties.partner(1));
    assertEquals(1, parties.partner(2));
    assertThrows(Problem.class, () -> parties.partner(3));
  }

  @Test
  void boundedDeadlockRetry() {
    var attempts = new AtomicInteger();
    var writes = new Writes(new UnitOfWork());
    assertThrows(CannotAcquireLockException.class, () ->
      writes.run(() -> {
        attempts.incrementAndGet();
        throw new CannotAcquireLockException("test", new SQLException("deadlock", "40P01"));
      })
    );
    assertEquals(3, attempts.get());
  }

  @Test
  void signedIdentity() {
    byte[] key = new byte[48];
    new SecureRandom().nextBytes(key);
    var jwt = new JwtUtils(Base64.getEncoder().encodeToString(key));
    String token = jwt.generate(42);
    assertEquals(42, jwt.verify(token));
    new SecureRandom().nextBytes(key);
    var other = new JwtUtils(Base64.getEncoder().encodeToString(key));
    assertThrows(JwtException.class, () -> other.verify(token));
  }
}
