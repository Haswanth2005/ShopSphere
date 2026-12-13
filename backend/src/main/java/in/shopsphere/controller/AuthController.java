package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.Identity;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@lombok.RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class AuthController {
  private final Identity identity;
  private final Store db;
  private final org.springframework.beans.factory.ObjectProvider<MailSender> mail;

  @Value("${app.origin}")
  String origin;

  @Value("${SMTP_FROM:}")
  String from;

  public record Credentials(
      @NotBlank @Email @Size(max = 180) String email, @NotBlank @Size(max = 72) String password) {}

  public record Registration(
      @NotBlank @Size(max = 80) String name,
      @NotBlank @Email @Size(max = 180) String email,
      @NotBlank String password) {}

  public record EmailOnly(@NotBlank @Email @Size(max = 180) String email) {}

  public record Reset(@NotBlank String token, @NotBlank String password) {}

  @PostMapping("/auth/register")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public void register(@Valid @RequestBody Registration b) {
    identity.create(b.name, b.email, b.password, 1);
  }

  @PostMapping("/auth/login")
  public void login(
      @Valid @RequestBody Credentials b,
      @CookieValue(defaultValue = "") String refresh,
      HttpServletResponse r) {
    identity.login(identity.verify(b.email, b.password), r, refresh);
  }

  @PostMapping("/auth/refresh")
  public void refresh(@CookieValue(defaultValue = "") String refresh, HttpServletResponse r) {
    identity.rotate(refresh, r);
  }

  @PostMapping("/auth/logout")
  public void logout(@CookieValue(defaultValue = "") String refresh, HttpServletResponse r) {
    identity.logout(refresh, r);
  }

  @PostMapping("/auth/forgot-password")
  public void forgot(@Valid @RequestBody EmailOnly b) {
    String token = identity.recovery(b.email);
    if (token == null) return;
    if (from.isBlank()) {
      log.warn("No SMTP sender configured for password reset");
      return;
    }
    var msg = new SimpleMailMessage();
    msg.setFrom(from);
    msg.setTo(b.email);
    msg.setSubject("Reset your ShopSphere password");
    msg.setText("Expires in 20 minutes. " + origin + "/#reset/" + token);
    try {
      mail.getObject().send(msg);
    } catch (RuntimeException e) {
      log.warn("Password reset mail could not be sent");
    }
  }

  @PostMapping("/auth/reset-password")
  public void reset(@Valid @RequestBody Reset b) {
    identity.reset(b.token, b.password);
  }

  @GetMapping("/me")
  public Row me() {
    var u = db.one("select id,name,email,created_at from users where id=?", user());
    u.put("admin", admin());
    return u;
  }

  @PutMapping("/me")
  public void profile(@RequestBody Map<String, String> b) {
    String name = b.getOrDefault("name", "").strip();
    check(!name.isBlank() && name.length() <= 80, "Enter your name.");
    db.run("update users set name=? where id=?", name, user());
  }

  @PutMapping("/me/password")
  public void password(@Valid @RequestBody Reset b) {
    identity.verify(me().str("email"), b.token);
    identity.change(user(), b.password);
  }

  @PostMapping("/newsletter")
  public void newsletter(@Valid @RequestBody EmailOnly b) {
    db.run("insert ignore into newsletter_subscribers(email) values(?)", b.email);
  }

  @GetMapping("/notifications")
  public List<Row> alerts() {
    return db.rows("select * from notifications where user_id=? order by id desc limit 30", user());
  }

  @PutMapping("/notifications")
  public void seen() {
    db.run("update notifications set seen=1 where user_id=?", user());
  }
}
