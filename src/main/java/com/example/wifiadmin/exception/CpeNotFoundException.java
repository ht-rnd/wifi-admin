package com.example.wifiadmin.exception;

public class CpeNotFoundException extends WifiPlatformException {
    public CpeNotFoundException(String cpeId) {
        super("CPE s ID " + cpeId + " nije pronađen na platformi", "CPE_NOT_FOUND", 404);
    }
}
