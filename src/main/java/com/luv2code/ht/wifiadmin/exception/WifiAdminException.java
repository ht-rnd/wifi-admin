package com.luv2code.ht.wifiadmin.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class WifiAdminException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final String message;
    private final String messageKey;
    private final Throwable cause;

    public WifiAdminException(HttpStatus httpStatus, String message, String messageKey) {
        this.httpStatus = httpStatus;
        this.message = message;
        this.messageKey = messageKey;
        this.cause = null;
    }

    public WifiAdminException(HttpStatus httpStatus, String message, String messageKey, Throwable cause) {
        this.httpStatus = httpStatus;
        this.message = message;
        this.messageKey = messageKey;
        this.cause = cause;
    }
}
