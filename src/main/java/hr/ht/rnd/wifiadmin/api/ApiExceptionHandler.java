package hr.ht.rnd.wifiadmin.api;

import hr.ht.rnd.wifiadmin.platform.PlatformCommunicationException;
import hr.ht.rnd.wifiadmin.service.CpeNotFoundException;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.client.SoapFaultClientException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(CpeNotFoundException.class)
    ResponseEntity<ErrorBody> cpeNotFound(CpeNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), "CPE_NOT_FOUND");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> invalidBody(MethodArgumentNotValidException exception) {
        var message = exception.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage).distinct().collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, message, "INVALID_REQUEST");
    }

    @ExceptionHandler({ConstraintViolationException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErrorBody> badRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, "Invalid request", "INVALID_REQUEST");
    }

    @ExceptionHandler(SoapFaultClientException.class)
    ResponseEntity<ErrorBody> soapFault(SoapFaultClientException exception) {
        var reason = exception.getFaultStringOrReason();
        var normalized = reason == null ? "" : reason.toLowerCase();
        if (normalized.contains("not found") || normalized.contains("ne postoji")) {
            return error(HttpStatus.NOT_FOUND, reason, "CPE_NOT_FOUND");
        }
        return error(HttpStatus.BAD_GATEWAY, "SOAP platform rejected the request", "PLATFORM_ERROR");
    }

    @ExceptionHandler({WebServiceIOException.class, SoapMessageCreationException.class, PlatformCommunicationException.class})
    ResponseEntity<ErrorBody> platformUnavailable(Exception exception) {
        return error(HttpStatus.BAD_GATEWAY, "Unable to communicate with SOAP platform", "PLATFORM_UNAVAILABLE");
    }

    private ResponseEntity<ErrorBody> error(HttpStatus status, String message, String code) {
        return ResponseEntity.status(status).body(new ErrorBody(message, code));
    }
}
