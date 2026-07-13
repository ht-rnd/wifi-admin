package hr.telekom.wifi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Error response body, matching the {@code ErrorBody} schema in
 * openapi/openapi.yaml.
 */
public record ErrorBody(
        @Schema(description = "Human-readable error message") String message,
        @Schema(description = "Machine-readable error code") String code
) {
}
