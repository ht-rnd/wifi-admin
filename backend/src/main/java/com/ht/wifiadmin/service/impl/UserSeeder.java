package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.model.dto.Role;
import com.ht.wifiadmin.model.jpa.UserEntity;
import com.ht.wifiadmin.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the two demo users on startup when the {@code app_user} table is empty (passwords BCrypt-hashed):
 * {@code admin}/{@code admin123} (ADMIN) and {@code viewer}/{@code viewer123} (VIEWER). Demo credentials only —
 * never use as-is in a real deployment.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        userRepository.save(newUser("admin", "admin123", Role.ADMIN));
        userRepository.save(newUser("viewer", "viewer123", Role.VIEWER));
        log.info("Seeded demo users: admin (ADMIN), viewer (VIEWER)");
    }

    private UserEntity newUser(String username, String rawPassword, Role role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        return user;
    }
}
