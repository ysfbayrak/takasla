package takasla.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtUtils {

  private final SecretKey key;

  public JwtUtils(@Value("${JWT_SECRET}") String secret) {
    key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
  }

  public String generate(long id) {
    return Jwts.builder()
      .subject(Long.toString(id))
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + 3600000L))
      .signWith(key)
      .compact();
  }

  public long verify(String token) {
    return Long.parseLong(
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject()
    );
  }
}
