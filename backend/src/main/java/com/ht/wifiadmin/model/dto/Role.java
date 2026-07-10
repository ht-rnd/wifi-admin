package com.ht.wifiadmin.model.dto;

/**
 * Application role for the secured {@code /2.0} endpoints. {@code ADMIN} has full access (GET + PUT),
 * {@code VIEWER} is read-only (GET). Mapped to a Spring Security authority {@code ROLE_ADMIN} / {@code ROLE_VIEWER}.
 */
public enum Role {
    ADMIN,
    VIEWER
}
