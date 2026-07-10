package com.ht.wifiadmin.model.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Login request for {@code POST /auth/login}.
 *
 * @param username the account username
 * @param password the raw password (checked against the stored BCrypt hash)
 */
public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}
