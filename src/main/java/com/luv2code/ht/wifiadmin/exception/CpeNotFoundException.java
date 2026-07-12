package com.luv2code.ht.wifiadmin.exception;

import static org.springframework.http.HttpStatus.NOT_FOUND;

public class CpeNotFoundException extends WifiAdminException {

    public CpeNotFoundException(String message) {
        super(NOT_FOUND, message, "cpe.not.found");
    }
}
