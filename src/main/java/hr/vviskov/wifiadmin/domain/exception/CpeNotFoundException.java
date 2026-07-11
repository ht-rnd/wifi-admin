package hr.vviskov.wifiadmin.domain.exception;

public class CpeNotFoundException extends RuntimeException {

    private final String cpeId;

    public CpeNotFoundException(String cpeId) {
        super("CPE with id '%s' not found on platform".formatted(cpeId));
        this.cpeId = cpeId;
    }

    public String cpeId() {
        return cpeId;
    }
}
