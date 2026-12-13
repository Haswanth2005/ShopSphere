package in.shopsphere.utility;

import org.springframework.security.core.context.SecurityContextHolder;

public final class Session {
  public static long user() {
    return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
  }

  public static boolean admin() {
    return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
  }
}
