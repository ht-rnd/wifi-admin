package com.ht.wifiadmin.common;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;

/**
 * @author Igor Vukovic
 */
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class HeaderConsts {

    /**
     * MDC key under which the per-request correlation id is stored.
     */
    public static final String CORRELATION_ID = "correlationId";

    /**
     * HTTP header used to accept/propagate the correlation id.
     */
    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

}
