package com.studyield.backend.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret:}")
    private String jwtSecret = java.util.UUID.randomUUID().toString() + java.util.UUID.randomUUID();

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationInMs = 86400000L;

    @org.springframework.beans.factory.annotation.Autowired
    private com.studyield.backend.repository.UserRepository users;

    private String version(UUID id) {
        if (users == null) return "";
        return java.util.Objects.toString(users.findById(id).orElseThrow(IllegalArgumentException::new).tokenVersion,"");
    }

    private SecretKey getSigningKey() {
        if (jwtSecret == null || jwtSecret.isBlank()) throw new IllegalStateException("JWT signing secret must not be empty");
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UUID userId, String email) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationInMs);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("version",version(userId))
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public UUID getUserIdFromJWT(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return UUID.fromString(claims.getSubject());
    }

    public String getEmailFromJWT(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return claims.get("email", String.class);
    }

    public boolean validateToken(String authToken) {
        try {
            var claims = Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(authToken).getPayload();
            return version(UUID.fromString(claims.getSubject())).equals(claims.get("version",String.class));
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}
