package hr.ht.wifiadmin.api;

import hr.ht.wifiadmin.api.dto.ErrorBody;
import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.exception.ValidationException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Mapira iznimke u HTTP statuse i {@link ErrorBody} iz OpenAPI specifikacije. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String CPE_NOT_FOUND = "CPE_NOT_FOUND";
    public static final String PLATFORM_ERROR = "PLATFORM_ERROR";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Bean Validation na DTO-u (@NotBlank, @NotNull, @Size). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleBeanValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message, VALIDATION_ERROR);
    }

    /** Neispravan JSON ili nepoznata enum vrijednost (npr. wifiBand = "BAND_6_GHZ"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleUnreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "Neispravno tijelo zahtjeva (JSON ili vrijednost polja)", VALIDATION_ERROR);
    }

    /** Poslovna pravila (lozinka vs. tip šifriranja). */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorBody> handleValidation(ValidationException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), VALIDATION_ERROR);
    }

    @ExceptionHandler(CpeNotFoundException.class)
    public ResponseEntity<ErrorBody> handleNotFound(CpeNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), CPE_NOT_FOUND);
    }

    @ExceptionHandler(PlatformException.class)
    public ResponseEntity<ErrorBody> handlePlatform(PlatformException e) {
        return error(HttpStatus.BAD_GATEWAY, e.getMessage(), PLATFORM_ERROR);
    }

    /**
     * Sve ostalo. Spring-ove standardne greške (405, 415, nepoznata ruta...) zadržavaju svoj status;
     * nepredviđene greške postaju 500 bez otkrivanja detalja klijentu.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleOther(Exception e) {
        if (e instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            String detail = errorResponse.getBody().getDetail();
            return error(status, detail != null ? detail : e.getMessage(), "HTTP_" + status.value());
        }
        log.error("Neočekivana greška", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Neočekivana greška na serveru", INTERNAL_ERROR);
    }

    private static ResponseEntity<ErrorBody> error(HttpStatusCode status, String message, String code) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(message, code));
    }
}
