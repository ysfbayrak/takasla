package takasla;

import static takasla.Problem.*;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

record LoginRequest(
  @NotBlank @Email @Size(max = 254) String email,
  @NotBlank @Size(max = 72) String password
) {}

record Registration(
  @NotBlank @Size(max = 50) String username,
  @NotBlank @Email @Size(max = 254) String email,
  @NotBlank @Size(min = 8, max = 72) String password
) {}

@Service
class Accounts {

  private final Sql db;
  private final BCryptPasswordEncoder encoder;
  private final JwtUtils tokens;

  Accounts(Sql db, BCryptPasswordEncoder encoder, JwtUtils tokens) {
    this.db = db;
    this.encoder = encoder;
    this.tokens = tokens;
  }

  Map<String, String> register(Registration r) {
    valid(r.password().getBytes(StandardCharsets.UTF_8).length <= 72);
    long id = db.id(
      "INSERT INTO users(username,email,password_hash) VALUES(?,?,?) RETURNING user_id",
      r.username().strip(),
      r.email().toLowerCase(Locale.ROOT),
      encoder.encode(r.password())
    );
    return Map.of("token", tokens.generate(id));
  }

  Map<String, String> login(LoginRequest r) {
    valid(r.password().getBytes(StandardCharsets.UTF_8).length <= 72);
    var users = db.rows(
      "SELECT user_id,password_hash,is_suspended FROM users WHERE email=?",
      r.email().toLowerCase(Locale.ROOT)
    );
    if (
      users.isEmpty() ||
      !encoder.matches(r.password(), (String) users.getFirst().get("password_hash")) ||
      Boolean.TRUE.equals(users.getFirst().get("is_suspended"))
    ) throw new Problem(401, "E-posta veya parola geçersiz ya da hesap askıda.");
    return Map.of("token", tokens.generate((long) users.getFirst().get("user_id")));
  }

  Map<String, Object> active(long id) {
    return db.one("SELECT user_id,username,role FROM users WHERE user_id=? AND NOT is_suspended", id);
  }

  // Sorted locks also serialize account suspension with writes by that account.
  void lock(long actor, long... others) {
    var ids = new TreeSet<Long>();
    ids.add(actor);
    for (long id : others) ids.add(id);
    for (long id : ids)
      allow(
        !db
          .one("SELECT is_suspended FROM users WHERE user_id=? FOR UPDATE", id)
          .get("is_suspended")
          .equals(true)
      );
  }

  void admin(long id) {
    allow(
      "Admin".equals(
        db.one("SELECT role FROM users WHERE user_id=? AND NOT is_suspended FOR UPDATE", id).get("role")
      )
    );
  }
}
