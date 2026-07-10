package com.ht.wifiadmin.inf.exception;

/**
 * Login failed — unknown username or wrong password (maps to HTTP 401). Carries a deliberately generic
 * message so it never reveals whether the username exists.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}
