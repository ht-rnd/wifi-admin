package com.luv2code.ht.wifiadmin.exception;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

public class CryptoException extends WifiAdminException {

    public CryptoException(String message, Throwable cause) {
        super(INTERNAL_SERVER_ERROR, message, "wifi.crypto.error", cause);
    }
}
