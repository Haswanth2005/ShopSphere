package in.shopsphere.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class Tokens {
  private final SecureRandom random = new SecureRandom();
  private final SecretKeySpec key;
  final NimbusJwtDecoder decoder;

  public Tokens(@Value("${app.secret}") String secret) {
    if (secret.length() < 32) throw new IllegalArgumentException("JWT_SECRET needs 32+ characters");
    key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    decoder = NimbusJwtDecoder.withSecretKey(key).build();
  }

  public String random() {
    byte[] b = new byte[32];
    random.nextBytes(b);
    return HexFormat.of().formatHex(b);
  }

  public String hash(String raw) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public String sign(long uid, long session) {
    var claims =
        new JWTClaimsSet.Builder()
            .subject("" + uid)
            .claim("sid", session)
            .expirationTime(Date.from(Instant.now().plusSeconds(900)))
            .build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
    try {
      jwt.sign(new MACSigner(key));
      return jwt.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }
}
