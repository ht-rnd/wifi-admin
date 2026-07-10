package com.ht.wifiadmin.inf.exception;

import lombok.Getter;

/**
 * A business rule on the WiFi configuration was violated, e.g. a secured network without a
 * password (maps to HTTP 400 Bad Request). Carries a stable machine-readable {@code code}.
 */
@Getter
public class InvalidWifiConfigException extends RuntimeException {

    private final String code;

    /**
     * @param code    stable machine-readable error code (e.g. {@code PASSWORD_REQUIRED})
     * @param message human-readable explanation returned to the client
     */
    public InvalidWifiConfigException(String code, String message) {
        super(message);
        this.code = code;
    }
}
