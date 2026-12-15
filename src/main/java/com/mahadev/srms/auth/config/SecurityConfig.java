package com.mahadev.srms.auth.config;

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
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;

import java.io.IOException;
import java.util.List;

/**
 * Login for the whole app. The React screens and their files are public (they hold no data); every /api call
 * except logging in needs a logged-in session. The session lives in an HttpOnly cookie, so invoice PDFs and
 * uploaded documents opened as plain links keep working. Changes (POST/PUT/PATCH/DELETE) must also send the
 * XSRF-TOKEN cookie back in the X-XSRF-TOKEN header, which stops other websites from acting as the user.
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(AdminAccountProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository,
                                            SecurityContextRepository securityContextRepository) throws Exception {
        HttpStatusReturningLogoutSuccessHandler logoutDone = new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT);
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        // The React app itself (index.html, /assets/**, screen routes such as /customers/4).
                        .anyRequest().permitAll())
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
                            writeProblem(response, HttpStatus.FORBIDDEN, "Access denied",
                                    "The request was refused. Refresh the page and try again.");
                        }));
        return http.build();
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
    SessionAuthenticationStrategy loginSessionStrategy(CsrfTokenRepository csrfTokenRepository) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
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
