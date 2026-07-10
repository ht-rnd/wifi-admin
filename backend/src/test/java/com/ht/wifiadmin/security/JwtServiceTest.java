package com.ht.wifiadmin.security;

import com.ht.wifiadmin.inf.config.JwtProperties;
import com.ht.wifiadmin.model.dto.Role;
import com.ht.wifiadmin.model.jpa.UserEntity;
import com.ht.wifiadmin.service.impl.JwtService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit test for {@link JwtService}: token generation (username + role claims), expiry handling, and rejection
 * of tampered / wrongly-signed tokens.
 */
class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long!!";

    private static JwtService service(int expirationMinutes) {
        return new JwtService(new JwtProperties(SECRET, expirationMinutes));
    }

    private static UserEntity user(String username, Role role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setRole(role);
        return user;
    }

    @Test
    void generatesValidTokenCarryingUsernameAndRole() {
        JwtService jwt = service(15);
        String token = jwt.generateToken(user("admin", Role.ADMIN));

        assertThat(jwt.isTokenValid(token)).isTrue();
        assertThat(jwt.extractUsername(token)).isEqualTo("admin");
        assertThat(jwt.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwt = service(-1); // expiration one minute in the past
        String token = jwt.generateToken(user("viewer", Role.VIEWER));

        assertThat(jwt.isTokenValid(token)).isFalse();
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwt = service(15);
        String token = jwt.generateToken(user("admin", Role.ADMIN));
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("A") ? "B" : "A");

        assertThat(jwt.isTokenValid(tampered)).isFalse();
    }

    @Test
    void rejectsTokenSignedWithADifferentSecret() {
        String token = service(15).generateToken(user("admin", Role.ADMIN));
        JwtService other = new JwtService(new JwtProperties("a-totally-different-secret-32-bytes-xx", 15));

        assertThat(other.isTokenValid(token)).isFalse();
    }
}
