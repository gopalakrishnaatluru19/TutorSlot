package dev.tutorslot;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
class AuthController {
  record Login(
      @Email @NotBlank @Size(max = 180) String email, @NotBlank @Size(max = 72) String password) {}

  record Register(
      @NotBlank @Size(max = 80) String name,
      @Email @NotBlank @Size(max = 180) String email,
      @NotBlank @Size(min = 8, max = 72) String password) {}

  private final Accounts accounts;
  private final BCryptPasswordEncoder passwords;

  AuthController(Accounts accounts, BCryptPasswordEncoder passwords) {
    this.accounts = accounts;
    this.passwords = passwords;
  }

  @GetMapping("/me")
  Viewer me(HttpServletRequest req) {
    return Viewer.require(req);
  }

  @PostMapping("/login")
  Viewer login(@Valid @RequestBody Login input, HttpServletRequest req) {
    var a =
        accounts
            .findByEmail(normalize(input.email()))
            .filter(
                u ->
                    input.password().getBytes(StandardCharsets.UTF_8).length <= 72
                        && passwords.matches(input.password(), u.passwordHash))
            .orElseThrow(() -> ApiError.login("Email or password is incorrect"));
    return session(a, req);
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  Viewer register(@Valid @RequestBody Register input, HttpServletRequest req) {
    if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
      throw ApiError.bad("Password must fit within 72 UTF-8 bytes");
    var a = new Account();
    a.name = input.name().strip();
    a.email = normalize(input.email());
    a.role = Account.Role.STUDENT;
    a.passwordHash = passwords.encode(input.password());
    try {
      return session(accounts.saveAndFlush(a), req);
    } catch (DataIntegrityViolationException e) {
      throw ApiError.conflict("EMAIL_IN_USE", "Email already registered");
    }
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void logout(HttpServletRequest req) {
    var s = req.getSession(false);
    if (s != null) s.invalidate();
  }

  private String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  private Viewer session(Account a, HttpServletRequest req) {
    var old = req.getSession(false);
    if (old != null) old.invalidate();
    var viewer = new Viewer(a.id, a.name, a.email, a.role);
    req.getSession(true).setAttribute("viewer", viewer);
    return viewer;
  }
}
