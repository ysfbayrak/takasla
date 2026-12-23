package takasla.service;

import static takasla.exception.Problem.*;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import takasla.dto.LoginRequest;
import takasla.dto.Registration;
import takasla.exception.Problem;
import takasla.model.Account;
import takasla.repository.AccountRepository;
import takasla.security.JwtUtils;

@Service
public class AccountService {

  private final AccountRepository store;
  private final BCryptPasswordEncoder encoder;
  private final JwtUtils tokens;

  AccountService(AccountRepository store, BCryptPasswordEncoder encoder, JwtUtils tokens) {
    this.store = store;
    this.encoder = encoder;
    this.tokens = tokens;
  }

  public Map<String, String> register(Registration r) {
    valid(r.password().getBytes(StandardCharsets.UTF_8).length <= 72);
    long id = store.create(
      r.username().strip(),
      r.email().toLowerCase(Locale.ROOT),
      encoder.encode(r.password())
    );
    return Map.of("token", tokens.generate(id));
  }

  public Map<String, String> login(LoginRequest r) {
    valid(r.password().getBytes(StandardCharsets.UTF_8).length <= 72);
    var users = store.findByEmail(r.email().toLowerCase(Locale.ROOT));
    if (
      users.isEmpty() ||
      !encoder.matches(r.password(), users.getFirst().passwordHash()) ||
      users.getFirst().isSuspended()
    ) throw new Problem(401, "Invalid email or password, or the account is suspended.");
    return Map.of("token", tokens.generate(users.getFirst().userId()));
  }

  public Account active(long id) {
    return store.active(id);
  }

  // Sorted locks also serialize account suspension with writes by that account.
  public void lock(long actor, long... others) {
    var ids = new TreeSet<Long>();
    ids.add(actor);
    for (long id : others) ids.add(id);
    for (long id : ids) allow(!store.lockSuspension(id));
  }

  public void admin(long id) {
    allow("Admin".equals(store.lockRole(id)));
  }
}
