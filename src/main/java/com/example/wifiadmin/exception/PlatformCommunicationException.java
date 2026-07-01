package com.example.wifiadmin.exception;

public class PlatformCommunicationException extends WifiPlatformException {
    public PlatformCommunicationException(String message, Throwable cause) {
        super(message, "PLATFORM_ERROR", 502, cause);
    }

    public PlatformCommunicationException(String message) {
        super(message, "PLATFORM_ERROR", 502);
    }
}
