package hr.ht.wifiadmin.exception;

/**
 * Greška u komunikaciji s vanjskom SOAP platformom: SOAP fault, HTTP greška,
 * neispravan odgovor, timeout ili nedostupnost (REST 502).
 */
public class PlatformException extends RuntimeException {

    public PlatformException(String message) {
        super(message);
    }

    public PlatformException(String message, Throwable cause) {
        super(message, cause);
    }
}
