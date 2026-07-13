package hr.telekom.wifi.soap;

/**
 * Raised when the platform reports that a CPE does not exist (SOAP fault with a
 * {@code NotFound} fault code). Maps to HTTP 404 at the REST layer.
 */
public class CpeNotFoundException extends RuntimeException {

    private final String cpeId;

    public CpeNotFoundException(String cpeId, String faultString) {
        super(faultString);
        this.cpeId = cpeId;
    }

    public String getCpeId() {
        return cpeId;
    }
}
