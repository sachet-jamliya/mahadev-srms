package com.mahadev.srms.auth.config;

import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.auth.service.AppUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import java.io.IOException;
import java.util.List;

/**
 * Login and access rules for the whole app. The React screens and their files are public (they hold no data); every
 * /api call except logging in needs a logged-in session, and what it may do depends on the user's {@link UserRole}:
 * see {@link #apiRules}. The session lives in an HttpOnly cookie, so invoice PDFs and
 * uploaded documents opened as plain links keep working. Changes (POST/PUT/PATCH/DELETE) must also send the
 * XSRF-TOKEN cookie back in the X-XSRF-TOKEN header, which stops other websites from acting as the user.
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(AdminAccountProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository,
                                            SecurityContextRepository securityContextRepository,
                                            SessionRegistry sessionRegistry) throws Exception {
        HttpStatusReturningLogoutSuccessHandler logoutDone = new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT);
        http
                .authorizeHttpRequests(SecurityConfig::apiRules)
                // No limit on the number of logins; this lets LoginSessions end them when access is taken away.
                .sessionManagement(session -> session
                        .sessionConcurrency(concurrency -> concurrency
                                .maximumSessions(-1)
                                .sessionRegistry(sessionRegistry)
                                .expiredSessionStrategy(event -> writeProblem(event.getResponse(), HttpStatus.UNAUTHORIZED,
                                        "Not logged in", "Your access was changed. Please log in again."))))
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            log.info("User '{}' logged out", authentication == null ? "-" : authentication.getName());
                            logoutDone.onLogoutSuccess(request, response, authentication);
                        }))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) -> {
                            log.debug("Not logged in: {} {}", request.getMethod(), request.getRequestURI());
                            writeProblem(response, HttpStatus.UNAUTHORIZED, "Not logged in", "Please log in to continue.");
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            log.warn("Access denied: {} {} ({})", request.getMethod(), request.getRequestURI(),
                                    ex.getClass().getSimpleName());
                            writeProblem(response, HttpStatus.FORBIDDEN, "Access denied", ex instanceof CsrfException
                                    ? "The request was refused. Refresh the page and try again."
                                    : "Your login is not allowed to do this. Ask the owner if you need it.");
                        }));
        return http.build();
    }

    /**
     * Who may call what. The first matching line wins and the last /api line is owner only, so an address that is
     * not listed here stays closed to staff.
     */
    private static void apiRules(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        String admin = UserRole.ADMIN.name();
        String sales = UserRole.SALES.name();
        String mechanic = UserRole.MECHANIC.name();
        String[] everyone = {admin, sales, mechanic};
        String scooter = "/api/customers/*/vehicles/*";

        auth
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers("/api/auth/**").authenticated()

                // Deleting anything is for the owner.
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole(admin)

                // Service jobs, and what is needed to open one. Sales can open a job but not work on it.
                .requestMatchers(HttpMethod.GET, "/api/service-jobs/**").hasAnyRole(everyone)
                .requestMatchers(HttpMethod.POST, "/api/service-jobs/quick-open", scooter + "/service-jobs").hasAnyRole(everyone)
                .requestMatchers(HttpMethod.PUT, "/api/service-jobs/*").hasAnyRole(admin, mechanic)
                .requestMatchers(HttpMethod.POST, "/api/service-jobs/*/status").hasAnyRole(admin, mechanic)
                .requestMatchers(HttpMethod.GET, scooter, scooter + "/service-status", scooter + "/service-jobs",
                        "/api/customers/lookup", "/api/vehicles", "/api/vehicle-models/**").hasAnyRole(everyone)
                // Names only, for the "Sold by" and "Mechanic" lists; the rest of /api/employees is owner only.
                .requestMatchers(HttpMethod.GET, "/api/employees/active").hasAnyRole(everyone)

                // Customers, their scooters and papers, and invoices (cancelling one is owner only).
                .requestMatchers(HttpMethod.GET, "/api/customers/**", "/api/invoices/**", "/api/vehicles/insurance-copies")
                        .hasAnyRole(admin, sales)
                .requestMatchers(HttpMethod.POST, "/api/customers", "/api/customers/*/addresses", "/api/customers/*/notes",
                        "/api/customers/*/documents", "/api/customers/*/vehicles", scooter + "/insurance-copy",
                        scooter + "/invoices").hasAnyRole(admin, sales)
                .requestMatchers(HttpMethod.PUT, "/api/customers/*", "/api/customers/*/addresses/*", scooter)
                        .hasAnyRole(admin, sales)

                // Everything else: dashboard, employees, logins, model prices, cancelling, ...
                .requestMatchers("/api/**").hasRole(admin)
                // The React app itself (index.html, /assets/**, screen routes such as /customers/4).
                .anyRequest().permitAll();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the session registry when a session ends, so it doesn't keep old ones. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        // BCrypt, stored with a {bcrypt} prefix so the algorithm can be upgraded later without a reset.
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AppUserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Run on a successful login: new session id (blocks session fixation) and a fresh CSRF token. */
    @Bean
    SessionAuthenticationStrategy loginSessionStrategy(CsrfTokenRepository csrfTokenRepository,
                                                       SessionRegistry sessionRegistry) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new RegisterSessionAuthenticationStrategy(sessionRegistry),
                new CsrfAuthenticationStrategy(csrfTokenRepository)));
    }

    private static void writeProblem(HttpServletResponse response, HttpStatus status, String title, String detail)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":%d,\"title\":\"%s\",\"detail\":\"%s\"}"
                .formatted(status.value(), title, detail));
    }
}
