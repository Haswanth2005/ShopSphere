package in.shopsphere.validation;

import static in.shopsphere.exception.Problem.check;

import java.nio.charset.StandardCharsets;

public final class Password {
  public static void validate(String s) {
    check(
        s != null
            && s.getBytes(StandardCharsets.UTF_8).length <= 72
            && s.matches("(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,72}"),
        "Use 8–72 characters with uppercase, lowercase, number and symbol.");
  }
}
