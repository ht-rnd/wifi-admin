package hr.ht.wifiadmin.logging;

/** Ključevi u MDC-u (podaci koje logger automatski dodaje u svaku log liniju). */
public final class LogContext {

    /** ID zahtjeva ({@code X-Request-Id}) ili oznaka pozadinskog posla, npr. "sync". */
    public static final String REQUEST_ID = "requestId";

    private LogContext() {
    }
}
