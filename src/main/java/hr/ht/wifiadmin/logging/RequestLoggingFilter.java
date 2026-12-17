package hr.ht.wifiadmin.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Za svaki HTTP zahtjev:
 * <ol>
 *   <li>dodijeli request ID (preuzme {@code X-Request-Id} od klijenta ili generira novi),
 *       stavi ga u MDC pa ga imaju sve log linije tog zahtjeva, i vrati ga u odgovoru;</li>
 *   <li>na kraju zapiše jednu liniju: metoda, putanja, status, trajanje i korisnik.</li>
 * </ol>
 * Registrira se u {@code SecurityConfig}, unutar security lanca.
 */
public class RequestLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    /** Prihvaća samo kratke, sigurne vrijednosti od klijenta (bez razmaka i novih redova u logu). */
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = requestIdFrom(request);
        MDC.put(LogContext.REQUEST_ID, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            log.info("{} {} → {} ({} ms, korisnik: {})",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs, currentUser());
            MDC.remove(LogContext.REQUEST_ID);
        }
    }

    private static String requestIdFrom(HttpServletRequest request) {
        String fromClient = request.getHeader(REQUEST_ID_HEADER);
        if (fromClient != null && SAFE_REQUEST_ID.matcher(fromClient).matches()) {
            return fromClient;
        }
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "-" : authentication.getName();
    }
}
