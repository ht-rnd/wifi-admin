package com.ht.wifiadmin.inf.web.filter;

import com.ht.wifiadmin.service.impl.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Authenticates requests carrying a {@code Authorization: Bearer <token>} header. On a valid token the
 * {@link SecurityContextHolder} is populated with a {@code ROLE_<role>} authority; a missing token is left
 * to Spring Security to reject downstream (401), and an invalid/expired token is logged and ignored (the
 * request continues unauthenticated → also 401 on protected routes).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length());
            if (jwtService.isTokenValid(token)) {
                var authority = new SimpleGrantedAuthority("ROLE_" + jwtService.extractRole(token));
                var authentication = new UsernamePasswordAuthenticationToken(
                        jwtService.extractUsername(token), null, List.of(authority));
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                log.warn("Ignoring invalid or expired JWT on {} {}", request.getMethod(), request.getRequestURI());
            }
        }

        chain.doFilter(request, response);
    }
}
