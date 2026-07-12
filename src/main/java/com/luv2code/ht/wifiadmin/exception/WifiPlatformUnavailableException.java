package com.luv2code.ht.wifiadmin.exception;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

public class WifiPlatformUnavailableException extends WifiAdminException {

    public WifiPlatformUnavailableException(String message, Throwable cause) {
        super(BAD_GATEWAY, message, "wifi.platform.error", cause);
    }
}
