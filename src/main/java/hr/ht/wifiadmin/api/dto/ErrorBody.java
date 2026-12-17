package hr.ht.wifiadmin.api.dto;

/** Tijelo greške (OpenAPI shema {@code ErrorBody}). */
public record ErrorBody(String message, String code) {
}
