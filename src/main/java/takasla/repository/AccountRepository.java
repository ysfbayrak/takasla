package takasla.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import takasla.model.Account;
import takasla.model.Credentials;

@Repository
public class AccountRepository {

  private final Sql db;

  AccountRepository(Sql db) {
    this.db = db;
  }

  public long create(String username, String email, String hash) {
    return db.id(
      "INSERT INTO users(username,email,password_hash) VALUES(?,?,?) RETURNING user_id",
      username,
      email,
      hash
    );
  }

  public List<Credentials> findByEmail(String email) {
    return db.rows(
      Credentials.class,
      "SELECT user_id,password_hash,is_suspended FROM users WHERE email=?",
      email
    );
  }

  public Account active(long id) {
    return db.one(
      Account.class,
      "SELECT user_id,username,role FROM users WHERE user_id=? AND NOT is_suspended",
      id
    );
  }

  public Boolean lockSuspension(long id) {
    return db.value(Boolean.class, "SELECT is_suspended FROM users WHERE user_id=? FOR UPDATE", id);
  }

  public String lockRole(long id) {
    return db.value(
      String.class,
      "SELECT role FROM users WHERE user_id=? AND NOT is_suspended FOR UPDATE",
      id
    );
  }
}
