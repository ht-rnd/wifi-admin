package com.ht.wifiadmin.inf.exception;

/**
 * The upstream SOAP platform could not be reached or returned an unexpected fault
 * (maps to HTTP 502 Bad Gateway).
 */
public class PlatformException extends RuntimeException {

    /**
     * @param message human-readable description of the platform failure
     */
    public PlatformException(String message) {
        super(message);
    }

    /**
     * @param message human-readable description of the platform failure
     * @param cause   the underlying transport or SOAP error
     */
    public PlatformException(String message, Throwable cause) {
        super(message, cause);
    }
}
