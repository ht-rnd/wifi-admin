package hr.telekom.wifi.soap;

/**
 * Raised when the platform cannot be reached or returns an unexpected
 * fault/response (timeout, connection error, malformed XML, non-NotFound
 * fault). Maps to HTTP 502 at the REST layer.
 */
public class PlatformCommunicationException extends RuntimeException {

    public PlatformCommunicationException(String message) {
        super(message);
    }

    public PlatformCommunicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
