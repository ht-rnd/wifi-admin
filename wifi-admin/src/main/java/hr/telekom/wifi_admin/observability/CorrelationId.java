package hr.telekom.wifi_admin.observability;

import org.slf4j.MDC;

public final class CorrelationId {

    public static final String HEADER_NAME = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    private CorrelationId() {
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }
}
