package com.ht.wifiadmin.inf.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

import static com.ht.wifiadmin.common.HeaderConsts.CORRELATION_ID;
import static com.ht.wifiadmin.common.HeaderConsts.CORRELATION_ID_HEADER;


/**
 * @author Igor Vukovic
 */

@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
@Component
public class MDCLoggingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String correlationId = httpRequest.getHeader(CORRELATION_ID_HEADER);
        //  Create correlation ID if doesn't exist (test purpose, Postman etc.)
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
            log.debug("Generated new correlation ID: {}", correlationId);
        } else {
            log.debug("Using incoming correlation ID: {}", correlationId);
        }

        MDC.put(CORRELATION_ID, correlationId);

        httpResponse.setHeader(CORRELATION_ID_HEADER, correlationId);

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }
}

