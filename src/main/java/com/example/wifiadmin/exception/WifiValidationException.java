package com.example.wifiadmin.exception;

public class WifiValidationException extends WifiPlatformException {
    public WifiValidationException(String message) {
        super(message, "VALIDATION_ERROR", 400);
    }
}
