package com.ht.wifiadmin.model.dto;

/**
 * Error payload returned by the REST API ({@code ErrorBody} in openapi.yaml).
 */
public record ErrorBody(String message, String code) {
}
