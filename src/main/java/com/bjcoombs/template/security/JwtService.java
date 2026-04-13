package com.bjcoombs.template.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private static final Duration EXPIRATION = Duration.ofHours(1);

  private final SecretKey signingKey;

  public JwtService(final @Value("${jwt.secret}") String base64Secret) {
    this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
  }

  public String generateToken(final String userId, final String email, final String roleId) {
    final Instant now = Instant.now();
    return Jwts.builder()
        .subject(userId)
        .claim("email", email)
        .claim("role", roleId)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(EXPIRATION)))
        .signWith(signingKey)
        .compact();
  }

  public Jws<Claims> parseToken(final String token) {
    return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token);
  }

  public String extractUserId(final String token) {
    return parseToken(token).getPayload().getSubject();
  }

  public String extractRole(final String token) {
    return parseToken(token).getPayload().get("role", String.class);
  }
}
