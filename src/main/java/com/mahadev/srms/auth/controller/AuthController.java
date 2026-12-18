package com.mahadev.srms.auth.controller;

import com.mahadev.srms.auth.dto.ChangePasswordRequest;
import com.mahadev.srms.auth.dto.CurrentUserResponse;
import com.mahadev.srms.auth.dto.LoginRequest;
import com.mahadev.srms.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Log in, see who is logged in, and change your password. Logging out is POST /api/auth/logout (Spring Security). */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SessionAuthenticationStrategy loginSessionStrategy;
    private final SecurityContextRepository securityContextRepository;

    /** Sets the XSRF-TOKEN cookie, which the screens send back as the X-XSRF-TOKEN header on every change. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void csrf(CsrfToken token) {
        log.debug("GET csrf token");
        token.getToken(); // loading the token writes the cookie
    }

    @PostMapping("/login")
    public CurrentUserResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request,
                                     HttpServletResponse response) {
        log.debug("POST login for user '{}'", body.username());
        Authentication authentication = authService.authenticate(body.username(), body.password());
        loginSessionStrategy.onAuthentication(authentication, request, response);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return CurrentUserResponse.of(authService.currentUser(authentication.getName()));
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        log.debug("GET current user '{}'", authentication.getName());
        return CurrentUserResponse.of(authService.currentUser(authentication.getName()));
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest body, Authentication authentication) {
        log.debug("POST change password for user '{}'", authentication.getName());
        authService.changePassword(authentication.getName(), body);
    }
}
