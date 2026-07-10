package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.inf.exception.InvalidCredentialsException;
import com.ht.wifiadmin.model.dto.LoginRequest;
import com.ht.wifiadmin.model.dto.LoginResponse;
import com.ht.wifiadmin.model.jpa.UserEntity;
import com.ht.wifiadmin.repository.UserRepository;
import com.ht.wifiadmin.service.impl.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication endpoint. Exchanges username/password for a signed JWT used on the secured {@code /2.0}
 * endpoints. Open (no authentication) so callers can obtain a token.
 */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Authenticates a user and issues a JWT.
     *
     * @param request the username/password credentials
     * @return the signed token and the user's role (HTTP 200)
     * @throws InvalidCredentialsException if the username is unknown or the password does not match (HTTP 401,
     *                                     generic message — does not reveal whether the username exists)
     */
    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        UserEntity user = userRepository.findByUsername(request.username())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return new LoginResponse(jwtService.generateToken(user), user.getRole());
    }
}
