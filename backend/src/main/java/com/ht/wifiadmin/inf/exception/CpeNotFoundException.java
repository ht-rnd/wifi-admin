package com.ht.wifiadmin.inf.exception;

/**
 * The requested CPE does not exist on the platform (maps to HTTP 404).
 */
public class CpeNotFoundException extends RuntimeException {

    /**
     * @param cpeId the CPE id that was not found (embedded in the exception message)
     */
    public CpeNotFoundException(String cpeId) {
        super("CPE '" + cpeId + "' not found on the platform");
    }
}
