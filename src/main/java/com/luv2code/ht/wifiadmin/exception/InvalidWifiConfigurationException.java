package com.luv2code.ht.wifiadmin.exception;

import org.springframework.http.HttpStatus;

public class InvalidWifiConfigurationException extends WifiAdminException {

    public InvalidWifiConfigurationException(String message) {
        super(HttpStatus.BAD_REQUEST, message, "wifi.configuration.invalid");
    }
}
