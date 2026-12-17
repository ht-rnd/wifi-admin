package hr.ht.wifiadmin.exception;

/** Povreda poslovnog pravila na ulazu (REST 400), npr. WPA2_PSK bez lozinke. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
