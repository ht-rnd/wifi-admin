package hr.ht.rnd.wifiadmin.service;

public class CpeNotFoundException extends RuntimeException {
    public CpeNotFoundException(String cpeId) {
        super("CPE not found: " + cpeId);
    }
}
