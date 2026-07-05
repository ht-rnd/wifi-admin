package hr.telekom.wifi_admin.api.error;

import hr.telekom.wifi_admin.api.dto.ErrorBody;
import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.application.exception.PlatformCommunicationException;
import hr.telekom.wifi_admin.application.exception.WifiValidationException;
import hr.telekom.wifi_admin.observability.CorrelationId;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return badRequest(message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ErrorBody> handleConstraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining(", "));
        return badRequest(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorBody> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return badRequest("Malformed or unreadable JSON request body");
    }

    @ExceptionHandler(WifiValidationException.class)
    ResponseEntity<ErrorBody> handleWifiValidation(WifiValidationException exception) {
        return badRequest(exception.getMessage());
    }

    @ExceptionHandler(CpeNotFoundException.class)
    ResponseEntity<ErrorBody> handleCpeNotFound(CpeNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody(exception.getMessage(), ApiErrorCode.CPE_NOT_FOUND));
    }

    @ExceptionHandler(PlatformCommunicationException.class)
    ResponseEntity<ErrorBody> handlePlatformCommunication(PlatformCommunicationException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(errorBody(exception.getMessage(), ApiErrorCode.PLATFORM_COMMUNICATION_ERROR));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> handleUnexpected(Exception exception) {
        String correlationId = CorrelationId.current();
        log.error("Unexpected application error correlationId={}", correlationId, exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorBody("Unexpected application error", ApiErrorCode.INTERNAL_ERROR));
    }

    private ResponseEntity<ErrorBody> badRequest(String message) {
        return ResponseEntity.badRequest()
                .body(errorBody(message, ApiErrorCode.VALIDATION_ERROR));
    }

    private ErrorBody errorBody(String message, ApiErrorCode code) {
        return new ErrorBody(message, code.name(), CorrelationId.current());
    }
}
