package takasla.controller;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import takasla.dto.LoginRequest;
import takasla.dto.Registration;
import takasla.service.AccountService;

@RestController
@RequestMapping("/api")
public class AuthController {

  private final AccountService accounts;

  AuthController(AccountService accounts) {
    this.accounts = accounts;
  }

  @PostMapping("/register")
  Map<String, String> register(@Valid @RequestBody Registration data) {
    return accounts.register(data);
  }

  @PostMapping("/login")
  Map<String, String> login(@Valid @RequestBody LoginRequest data) {
    return accounts.login(data);
  }
}
