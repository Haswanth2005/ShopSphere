package in.shopsphere.security;

import in.shopsphere.repository.Store;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

@lombok.RequiredArgsConstructor
public class Gate extends OncePerRequestFilter {
  private final Store db;
  private final Tokens tokens;
  private final Map<String, Integer> hits = new ConcurrentHashMap<>();
  private long minute;

  private synchronized boolean limited(String ip) {
    long m = System.currentTimeMillis() / 60000;
    if (m != minute) {
      minute = m;
      hits.clear();
    }
    return hits.merge(ip, 1, Integer::sum) > 40;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws IOException, ServletException {
    String path = req.getRequestURI();
    if ((path.startsWith("/api/auth/") || path.equals("/api/assistant"))
        && limited(req.getRemoteAddr() + (path.endsWith("assistant") ? "chat" : "auth"))) {
      reject(res, 429, "Too many attempts. Try again in a minute.");
      return;
    }
    // Cross-origin pages cannot set this non-simple header. No CORS preflight is allowed.
    if (!Set.of("GET", "HEAD", "OPTIONS").contains(req.getMethod())
        && (!"1".equals(req.getHeader("X-Shop"))
            || "cross-site".equals(req.getHeader("Sec-Fetch-Site")))) {
      reject(res, 403, "Missing same-origin request header.");
      return;
    }
    if (req.getCookies() != null)
      for (Cookie c : req.getCookies())
        if (c.getName().equals("access")) {
          try {
            var jwt = tokens.decoder.decode(c.getValue());
            var roles =
                db.rows(
                    "select r.name from users u join refresh_tokens t on t.user_id=u.id join"
                        + " user_roles ur on ur.user_id=u.id join roles r on r.id=ur.role_id where"
                        + " u.active and u.id=? and t.id=? and t.expires>now()",
                    jwt.getSubject(),
                    jwt.getClaim("sid"));
            if (!roles.isEmpty())
              SecurityContextHolder.getContext()
                  .setAuthentication(
                      new UsernamePasswordAuthenticationToken(
                          jwt.getSubject(),
                          null,
                          roles.stream()
                              .map(r -> new SimpleGrantedAuthority("ROLE_" + r.str("name")))
                              .toList()));
          } catch (JwtException ignored) {
          }
        }
    chain.doFilter(req, res);
  }

  public static void reject(HttpServletResponse res, int status, String error) throws IOException {
    res.setStatus(status);
    res.setContentType("application/json");
    res.getWriter().write("{\"error\":\"" + error + "\"}");
  }
}
