package hr.telekom.wifi_admin.api.dto;

public record ErrorBody(String message, String code, String correlationId) {
}
