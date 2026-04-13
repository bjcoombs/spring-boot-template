package com.bjcoombs.template.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private static final String BASE64_SECRET =
      Base64.getEncoder()
          .encodeToString("test-secret-key-for-hs256-minimum-256-bits-required!!".getBytes());

  private JwtService jwtService;

  @BeforeEach
  void setUp() {
    jwtService = new JwtService(BASE64_SECRET);
  }

  @Test
  void generateTokenProducesParseableTokenWithExpectedClaims() {
    final String token = jwtService.generateToken("user-1", "alice@example.com", "user");

    final Jws<Claims> parsed = jwtService.parseToken(token);
    final Claims claims = parsed.getPayload();

    assertThat(claims.getSubject()).isEqualTo("user-1");
    assertThat(claims.get("email", String.class)).isEqualTo("alice@example.com");
    assertThat(claims.get("role", String.class)).isEqualTo("user");
    assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
  }

  @Test
  void extractUserIdAndRole() {
    final String token = jwtService.generateToken("user-42", "bob@example.com", "admin");
    assertThat(jwtService.extractUserId(token)).isEqualTo("user-42");
    assertThat(jwtService.extractRole(token)).isEqualTo("admin");
  }

  @Test
  void parseTokenRejectsExpiredToken() {
    final SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(BASE64_SECRET));
    final Date past = new Date(System.currentTimeMillis() - 10_000);
    final String expired =
        Jwts.builder()
            .subject("user-1")
            .issuedAt(new Date(past.getTime() - 1_000))
            .expiration(past)
            .signWith(key)
            .compact();

    assertThatThrownBy(() -> jwtService.parseToken(expired))
        .isInstanceOf(ExpiredJwtException.class);
  }

  @Test
  void parseTokenRejectsTamperedSignature() {
    final String token = jwtService.generateToken("user-1", "a@b.c", "user");
    final String tampered = token.substring(0, token.length() - 2) + "xx";
    assertThatThrownBy(() -> jwtService.parseToken(tampered)).isInstanceOf(RuntimeException.class);
  }
}
