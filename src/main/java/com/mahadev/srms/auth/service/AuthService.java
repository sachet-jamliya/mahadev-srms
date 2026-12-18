package com.mahadev.srms.auth.service;

import com.mahadev.srms.auth.dto.ChangePasswordRequest;
import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.repository.AppUserRepository;
import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Checks passwords, locks accounts after repeated failures, and changes passwords. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Verifies the username and password. Not transactional on purpose: a failed attempt must be counted
     * even though the login itself fails.
     */
    public Authentication authenticate(String username, String password) {
        String name = username.trim();
        try {
            Authentication result = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(name, password));
            recordSuccess(result.getName());
            log.info("User '{}' logged in", result.getName());
            return result;
        } catch (BadCredentialsException ex) {
            log.warn("Failed login for user '{}'", name);
            recordFailure(name);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AppUser currentUser(String username) {
        log.debug("Loading user '{}'", username);
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        AppUser user = currentUser(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            log.debug("Password change for user '{}' rejected: current password does not match", username);
            throw new BusinessRuleException("Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BusinessRuleException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        log.info("Password changed for user '{}'", user.getUsername());
    }

    private void recordSuccess(String username) {
        userRepository.findByUsernameIgnoreCase(username).ifPresent(user -> {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(Instant.now());
            userRepository.save(user);
        });
    }

    private void recordFailure(String username) {
        userRepository.findByUsernameIgnoreCase(username).ifPresent(user -> {
            int attempts = user.getFailedLoginAttempts() + 1;
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(Instant.now().plus(LOCK_DURATION));
                attempts = 0;
                log.warn("User '{}' locked for {} minutes after {} wrong passwords",
                        user.getUsername(), LOCK_DURATION.toMinutes(), MAX_FAILED_ATTEMPTS);
            }
            user.setFailedLoginAttempts(attempts);
            userRepository.save(user);
        });
    }
}
