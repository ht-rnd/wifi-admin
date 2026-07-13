package hr.telekom.wifi.service;

/**
 * Raised when a WiFi configuration violates a business rule (e.g. a
 * password-based encryption type without a password). Maps to HTTP 400.
 */
public class InvalidWifiConfigurationException extends RuntimeException {

    public InvalidWifiConfigurationException(String message) {
        super(message);
    }
}
