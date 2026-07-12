package com.luv2code.ht.wifiadmin.exception;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

public class WifiPlatformException extends WifiAdminException {

    public WifiPlatformException(String message, Throwable cause) {
        super(BAD_REQUEST, message, "wifi.platform.error", cause);
    }
}