package takasla;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class SecurityConfig {

  @Bean
  BCryptPasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http, JwtUtils tokens, Accounts accounts) throws Exception {
    return http
      .csrf(c -> c.disable())
      .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .exceptionHandling(e -> e.authenticationEntryPoint((req, res, x) -> res.setStatus(401)))
      .authorizeHttpRequests(a ->
        a
          .requestMatchers(
            "/",
            "/index.html",
            "/assets/**",
            "/error",
            "/api/login",
            "/api/register",
            "/api/catalog"
          )
          .permitAll()
          .requestMatchers("/api/admin/**")
          .hasRole("Admin")
          .anyRequest()
          .authenticated()
      )
      .addFilterBefore(new AuthTokenFilter(tokens, accounts), UsernamePasswordAuthenticationFilter.class)
      .build();
  }
}

@Component
class JwtUtils {

  private final SecretKey key;

  JwtUtils(@Value("${JWT_SECRET}") String secret) {
    key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
  }

  String generate(long id) {
    return Jwts.builder()
      .subject(Long.toString(id))
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + 3600000L))
      .signWith(key)
      .compact();
  }

  long verify(String token) {
    return Long.parseLong(
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject()
    );
  }
}

class AuthTokenFilter extends OncePerRequestFilter {

  private final JwtUtils tokens;
  private final Accounts accounts;

  AuthTokenFilter(JwtUtils tokens, Accounts accounts) {
    this.tokens = tokens;
    this.accounts = accounts;
  }

  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
    throws ServletException, IOException
  {
    String header = req.getHeader("Authorization");
    if (header != null) {
      try {
        if (!header.startsWith("Bearer ")) throw new IllegalArgumentException();
        long id = tokens.verify(header.substring(7));
        var user = accounts.active(id);
        var auth = new UsernamePasswordAuthenticationToken(
          id,
          null,
          List.of(new SimpleGrantedAuthority("ROLE_" + user.get("role")))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
      } catch (JwtException | IllegalArgumentException | Problem e) {
        res.setStatus(401);
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
