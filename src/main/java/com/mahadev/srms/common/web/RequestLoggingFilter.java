package com.mahadev.srms.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Writes one line per API call to the application log (what {@code docker compose logs -f app} shows), e.g.
 * {@code POST /api/service-jobs/12/status -> 200 (18 ms) user=Mahadev_Admin}. Only the path is logged: no query
 * string or body, so mobile numbers typed into searches and form data stay out of the log. 4xx calls are logged as
 * WARN and 5xx as ERROR. Turn off with LOG_REQUESTS=false.
 * <p>
 * Runs before Spring Security so calls it rejects (not logged in, bad CSRF token) are logged too; the user is read
 * from the session once the call is done.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private final boolean enabled;

    public RequestLoggingFilter(@Value("${srms.logging.requests:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Static files of the web app (JS, CSS, images) would only add noise.
        return !enabled || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            int status = response.getStatus();
            String line = "{} {} -> {} ({} ms) user={}";
            Object[] args = {request.getMethod(), request.getRequestURI(), status, ms, user(request)};
            if (status >= 500) {
                log.error(line, args);
            } else if (status >= 400) {
                log.warn(line, args);
            } else {
                log.info(line, args);
            }
        }
    }

    private static String user(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return "-";
        }
        try {
            Object context = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            Authentication auth = context instanceof SecurityContext sc ? sc.getAuthentication() : null;
            return auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated() ? "-" : auth.getName();
        } catch (IllegalStateException loggedOut) {
            return "-"; // the session was invalidated during this call (logout)
        }
    }
}
