package in.shopsphere.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class Problem extends ResponseStatusException {
  public Problem(String message) {
    this(400, message);
  }

  public Problem(int code, String message) {
    super(HttpStatus.valueOf(code), message);
  }

  public static void check(boolean valid, String message) {
    if (!valid) throw new Problem(message);
  }
}
