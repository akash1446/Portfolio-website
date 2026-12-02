package com.portfolio.security;
import com.portfolio.model.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class JwtService {
  private final SecretKey key; private final long ttl;
  public JwtService(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.ttl-minutes}") long minutes) {
    if (secret == null || secret.length() < 32) throw new IllegalStateException("Set JWT_SECRET (min 32 characters)");
    key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); ttl = minutes * 60_000;
  }
  public String create(User u) { return create(u, ttl); }
  public String create(User u, long ttlMillis) {
    long now = System.currentTimeMillis();
    return Jwts.builder().subject(u.id.toString()).issuedAt(new Date(now)).expiration(new Date(now + ttlMillis)).signWith(key).compact();
  }
  public Long parse(String token) { return Long.valueOf(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject()); }
  public long ttlSeconds() { return ttl / 1000; }
}
