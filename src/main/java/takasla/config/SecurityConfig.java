package takasla.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import takasla.security.AuthTokenFilter;
import takasla.security.JwtUtils;
import takasla.service.AccountService;

@Configuration
public class SecurityConfig {

  @Bean
  BCryptPasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecurityFilterChain filterChain(
    HttpSecurity http,
    JwtUtils tokens,
    AccountService accounts
  ) throws Exception {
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
