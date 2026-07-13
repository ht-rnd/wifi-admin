package hr.vviskov.wifiadmin.domain.exception;

public class WifiValidationException extends RuntimeException {

    private final String code;

    public WifiValidationException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
