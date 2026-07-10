package com.ht.wifiadmin.inf.exception.handler;

import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.inf.exception.InvalidCredentialsException;
import com.ht.wifiadmin.inf.exception.InvalidWifiConfigException;
import com.ht.wifiadmin.inf.exception.PlatformException;
import com.ht.wifiadmin.model.dto.ErrorBody;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.stream.Collectors;

/**
 * Maps application and framework exceptions to the {@code ErrorBody} contract with meaningful
 * HTTP statuses (400 / 404 / 502 / 500), as required by the OpenAPI spec.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // --- 400 Bad Request -------------------------------------------------------------------------

    @ExceptionHandler(InvalidWifiConfigException.class)
    public ResponseEntity<ErrorBody> handleInvalidConfig(InvalidWifiConfigException ex) {
        return badRequest(ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleBodyValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return badRequest(message.isBlank() ? "Invalid request" : message, "VALIDATION_ERROR");
    }

    @ExceptionHandler({HandlerMethodValidationException.class, ConstraintViolationException.class})
    public ResponseEntity<ErrorBody> handleParamValidation(Exception ex) {
        return badRequest("Invalid request parameter", "VALIDATION_ERROR");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleUnreadable(HttpMessageNotReadableException ex) {
        return badRequest("Malformed JSON request body", "MALFORMED_REQUEST");
    }

    // --- 401 Unauthorized (failed login) ---------------------------------------------------------

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorBody> handleInvalidCredentials(InvalidCredentialsException ex) {
        return status(HttpStatus.UNAUTHORIZED, ex.getMessage(), "INVALID_CREDENTIALS");
    }

    // --- 404 Not Found ---------------------------------------------------------------------------

    @ExceptionHandler(CpeNotFoundException.class)
    public ResponseEntity<ErrorBody> handleNotFound(CpeNotFoundException ex) {
        return status(HttpStatus.NOT_FOUND, ex.getMessage(), "CPE_NOT_FOUND");
    }

    // --- 502 Bad Gateway (upstream SOAP platform) ------------------------------------------------

    @ExceptionHandler(PlatformException.class)
    public ResponseEntity<ErrorBody> handlePlatform(PlatformException ex) {
        log.error("Upstream platform error", ex);
        return status(HttpStatus.BAD_GATEWAY,
                "Error communicating with the WiFi platform", "PLATFORM_ERROR");
    }

    // --- 500 fallback ----------------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return status(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", "INTERNAL_ERROR");
    }

    private static ResponseEntity<ErrorBody> badRequest(String message, String code) {
        return status(HttpStatus.BAD_REQUEST, message, code);
    }

    private static ResponseEntity<ErrorBody> status(HttpStatus httpStatus, String message, String code) {
        return ResponseEntity.status(httpStatus).body(new ErrorBody(message, code));
    }
}
