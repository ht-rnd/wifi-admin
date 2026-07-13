package hr.vviskov.wifiadmin.web.error;

import hr.vviskov.wifiadmin.domain.exception.CpeNotFoundException;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
import hr.vviskov.wifiadmin.domain.exception.WifiValidationException;
import hr.vviskov.wifiadmin.web.generated.model.ErrorBodyDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(CpeNotFoundException.class)
    ResponseEntity<ErrorBodyDto> handleNotFound(CpeNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(body("cpe.not_found", ex.getMessage()));
    }

    @ExceptionHandler(WifiValidationException.class)
    ResponseEntity<ErrorBodyDto> handleValidation(WifiValidationException ex) {
        return ResponseEntity.badRequest().body(body(ex.code(), ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErrorBodyDto> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(body("request.invalid", ex.getMessage()));
    }

    @ExceptionHandler(PlatformException.class)
    ResponseEntity<ErrorBodyDto> handlePlatform(PlatformException ex) {
        log.error("Platform error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(body("platform.error", "Upstream platform error"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBodyDto> handleGeneric(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body("internal.error", "Unexpected server error"));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> "%s %s".formatted(fe.getField(), fe.getDefaultMessage()))
                .orElse("Request validation failed");
        return ResponseEntity.status(status).body(body("request.invalid", message));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(status).body(body("request.malformed", "Malformed request body"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ErrorBodyDto) {
            return ResponseEntity.status(statusCode).headers(headers).body(body);
        }
        String code = statusCode.value() >= 500 ? "server.error" : "request.invalid";
        return ResponseEntity.status(statusCode).headers(headers)
                .body(body(code, ex.getMessage() == null ? statusCode.toString() : ex.getMessage()));
    }

    private static ErrorBodyDto body(String code, String message) {
        ErrorBodyDto dto = new ErrorBodyDto();
        dto.setCode(code);
        dto.setMessage(message);
        return dto;
    }
}
