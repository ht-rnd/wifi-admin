package com.ht.wifiadmin.model.dto;

/**
 * Login response for {@code POST /auth/login}.
 *
 * @param token the signed JWT to send as {@code Authorization: Bearer <token>} on {@code /2.0} calls
 * @param role  the authenticated user's role ({@code ADMIN} or {@code VIEWER})
 */
public record LoginResponse(String token, Role role) {
}
