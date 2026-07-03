package hr.ht.wifi_admin.web;

import hr.ht.wifi_admin.dto.APIResponse;
import hr.ht.wifi_admin.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SoapFaultClientException.class)
    public ResponseEntity<APIResponse> handleSoapFault(SoapFaultClientException ex) {
        String faultCode = ex.getFaultCode() != null ? ex.getFaultCode().getLocalPart() : "SoapFault";
        HttpStatus status = faultCode.toLowerCase().contains("notfound") ? HttpStatus.NOT_FOUND : HttpStatus.BAD_GATEWAY;
        log.error("SOAP fault from WiFi platform: code={}", faultCode, ex);
        return ResponseEntity.status(status).body(new APIResponse(ex.getFaultStringOrReason(), faultCode));
    }

    @ExceptionHandler(WebServiceIOException.class)
    public ResponseEntity<APIResponse> handleSoapTransportError(WebServiceIOException ex) {
        log.error("Could not reach WiFi platform", ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new APIResponse("Could not reach WiFi platform: " + ex.getMessage(), "BadGateway"));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<APIResponse> handleNotFound(NotFoundException ex) {
        log.error("Resource not found", ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new APIResponse(ex.getMessage(), "NotFound"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<APIResponse> handleValidationError(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.error("Validation failed: {}", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new APIResponse(message, "BadRequest"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<APIResponse> handleMalformedRequest(HttpMessageNotReadableException ex) {
        log.error("Malformed request body", ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new APIResponse("Malformed request body", "BadRequest"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<APIResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new APIResponse(ex.getMessage(), "InternalError"));
    }
}