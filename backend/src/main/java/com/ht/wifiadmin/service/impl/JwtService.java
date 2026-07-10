package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.inf.config.JwtProperties;
import com.ht.wifiadmin.model.jpa.UserEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Issues and verifies the HS256 JWTs used to authenticate the secured {@code /2.0} endpoints. Tokens carry
 * the username ({@code sub}) and the user's {@code role} claim, and expire after {@code app.jwt.expiration-minutes}.
 * The signing key is derived from {@code app.jwt.secret}.
 */
@Service
public class JwtService {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey key;
    private final long expirationMillis;

    public JwtService(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = Duration.ofMinutes(properties.expirationMinutes()).toMillis();
    }

    /**
     * Issues a signed token for a user.
     *
     * @param user the authenticated user
     * @return a signed, compact JWT with {@code sub}=username and a {@code role} claim
     */
    public String generateToken(UserEntity user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim(ROLE_CLAIM, user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(key)
                .compact();
    }

    /**
     * @param token a JWT (assumed valid — call {@link #isTokenValid} first)
     * @return the username ({@code sub} claim)
     */
    public String extractUsername(String token) {
        return parse(token).getSubject();
    }

    /**
     * @param token a JWT (assumed valid — call {@link #isTokenValid} first)
     * @return the {@code role} claim
     */
    public String extractRole(String token) {
        return parse(token).get(ROLE_CLAIM, String.class);
    }

    /**
     * Verifies the token's signature and expiry.
     *
     * @param token the raw JWT
     * @return {@code true} if the token is well-formed, correctly signed and not expired; {@code false} otherwise
     */
    public boolean isTokenValid(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
