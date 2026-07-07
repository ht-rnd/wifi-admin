package hr.telekom.wifi_admin.application.exception;

public class PlatformCommunicationException extends RuntimeException {

    public PlatformCommunicationException(String message) {
        super(message);
    }

    public PlatformCommunicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
