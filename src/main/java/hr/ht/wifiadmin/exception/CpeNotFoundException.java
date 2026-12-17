package hr.ht.wifiadmin.exception;

/** Platforma je javila da CPE s danim cpeId ne postoji (REST 404). */
public class CpeNotFoundException extends RuntimeException {

    public CpeNotFoundException(String cpeId) {
        super("CPE '" + cpeId + "' ne postoji na platformi");
    }
}
