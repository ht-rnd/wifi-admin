package com.example.wifiadmin.exception;

import lombok.Getter;

@Getter
public class WifiPlatformException extends RuntimeException {
    private final String code;
    private final int httpStatus;

    public WifiPlatformException(String message, String code, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public WifiPlatformException(String message, String code, int httpStatus, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}
