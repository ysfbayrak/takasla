package takasla.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import takasla.exception.Problem;
import takasla.service.AccountService;

public class AuthTokenFilter extends OncePerRequestFilter {

  private final JwtUtils tokens;
  private final AccountService accounts;

  public AuthTokenFilter(JwtUtils tokens, AccountService accounts) {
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
          List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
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
