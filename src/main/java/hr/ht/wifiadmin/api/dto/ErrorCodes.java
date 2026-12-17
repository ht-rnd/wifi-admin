package hr.ht.wifiadmin.api.dto;

/** Vrijednosti polja {@code code} u {@link ErrorBody}; zajedničke za REST handler i sigurnosni sloj. */
public final class ErrorCodes {

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String CPE_NOT_FOUND = "CPE_NOT_FOUND";
    public static final String PLATFORM_ERROR = "PLATFORM_ERROR";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private ErrorCodes() {
    }
}
