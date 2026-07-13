package hr.telekom.wifi.web;

import hr.telekom.wifi.service.InvalidWifiConfigurationException;
import hr.telekom.wifi.soap.CpeNotFoundException;
import hr.telekom.wifi.soap.PlatformCommunicationException;
import hr.telekom.wifi.web.dto.ErrorBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Translates domain and framework exceptions into the {@link ErrorBody}
 * contract with the HTTP statuses defined in openapi/openapi.yaml.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CpeNotFoundException.class)
    public ResponseEntity<ErrorBody> handleNotFound(CpeNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorBody(ex.getMessage() != null ? ex.getMessage() : "CPE not found", "CPE_NOT_FOUND"));
    }

    @ExceptionHandler(InvalidWifiConfigurationException.class)
    public ResponseEntity<ErrorBody> handleInvalidConfig(InvalidWifiConfigurationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorBody(ex.getMessage(), "VALIDATION_ERROR"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleBeanValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorBody(message.isEmpty() ? "Invalid request" : message, "VALIDATION_ERROR"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorBody("Malformed request body", "VALIDATION_ERROR"));
    }

    @ExceptionHandler(PlatformCommunicationException.class)
    public ResponseEntity<ErrorBody> handlePlatformError(PlatformCommunicationException ex) {
        log.warn("Platform communication error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ErrorBody("Error communicating with the WiFi platform", "PLATFORM_ERROR"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorBody("Unexpected server error", "INTERNAL_ERROR"));
    }
}
