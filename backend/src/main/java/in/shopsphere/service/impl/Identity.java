package in.shopsphere.service.impl;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.entity.Account;
import in.shopsphere.exception.Problem;
import in.shopsphere.repository.*;
import in.shopsphere.security.Tokens;
import in.shopsphere.validation.Password;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Service
@lombok.RequiredArgsConstructor
@Transactional
public class Identity {
  private final Accounts users;
  private final Store db;
  private final Tokens tokens;
  private final BCryptPasswordEncoder encoder;

  @Value("${app.secure}")
  boolean secure;

  public Account create(String name, String email, String password, int role) {
    Password.validate(password);
    email = email.strip().toLowerCase(Locale.ROOT);
    if (users.findByEmail(email).isPresent()) throw new Problem(409, "Email already registered.");
    Account u = users.saveAndFlush(new Account(name, email, encoder.encode(password)));
    db.run("insert into user_roles(user_id,role_id) values(?,?)", u.getId(), role);
    db.run("insert into carts(user_id) values(?)", u.getId());
    db.run("insert into wishlists(user_id) values(?)", u.getId());
    return u;
  }

  public void init(boolean demo, String password, String admin, String email) {
    if (demo && password != null) {
      Password.validate(password);
      db.run(
          "update users set password=? where id between 1 and 20 and password='!'",
          encoder.encode(password));
    }
    if (admin != null && !admin.isBlank() && users.findByEmail(email).isEmpty())
      create("Store Admin", email, admin, 2);
  }

  public long verify(String email, String password) {
    var account =
        users.findByEmail(email).orElseThrow(() -> new Problem(401, "Invalid credentials."));
    if (!account.isActive() || !encoder.matches(password, account.getPassword()))
      throw new Problem(401, "Invalid credentials.");
    return account.getId();
  }

  private void cookie(HttpServletResponse r, String key, String value, int seconds) {
    r.addHeader(
        "Set-Cookie",
        ResponseCookie.from(key, value)
            .path(key.equals("access") ? "/" : "/api/auth")
            .sameSite("Strict")
            .httpOnly(true)
            .secure(secure)
            .maxAge(seconds)
            .build()
            .toString());
  }

  public void login(long id, HttpServletResponse r, String old) {
    db.run("delete from refresh_tokens where digest=?", tokens.hash(old));
    String token = tokens.random();
    long sid =
        db.insert(
            "insert into refresh_tokens(user_id,digest,expires) values(?,?,now()+interval 7 day)",
            id,
            tokens.hash(token));
    cookie(r, "access", tokens.sign(id, sid), 900);
    cookie(r, "refresh", token, 604800);
  }

  public void rotate(String old, HttpServletResponse r) {
    var rows =
        db.rows(
            "select user_id from refresh_tokens t join users u on u.id=t.user_id where digest=? and"
                + " expires>now() and u.active for update",
            tokens.hash(old));
    if (rows.isEmpty()) throw new Problem(401, "Session expired.");
    login(rows.getFirst().id("user_id"), r, old);
  }

  public void logout(String token, HttpServletResponse r) {
    db.run("delete from refresh_tokens where digest=?", tokens.hash(token));
    cookie(r, "access", "", 0);
    cookie(r, "refresh", "", 0);
  }

  public String recovery(String email) {
    var account = users.findByEmail(email);
    if (account.isEmpty() || !account.get().isActive()) return null;
    String raw = tokens.random();
    long id = account.get().getId();
    db.run("delete from password_reset_tokens where user_id=?", id);
    db.run(
        "insert into password_reset_tokens(user_id,digest,expires) values(?,?,now()+interval 20"
            + " minute)",
        id,
        tokens.hash(raw));
    return raw;
  }

  public void reset(String raw, String password) {
    var rows =
        db.rows(
            "select user_id from password_reset_tokens where digest=? and expires>now() for update",
            tokens.hash(raw));
    check(!rows.isEmpty(), "Reset link expired or invalid.");
    change(rows.getFirst().id("user_id"), password);
  }

  public void change(long id, String password) {
    Password.validate(password);
    db.run("update users set password=? where id=?", encoder.encode(password), id);
    db.run("delete from refresh_tokens where user_id=?", id);
    db.run("delete from password_reset_tokens where user_id=?", id);
  }
}
