package com.mahadev.srms.auth.service;

import com.mahadev.srms.auth.config.AdminAccountProperties;
import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.auth.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Creates the first admin account the first time the app runs against an empty user table, so nobody is locked out
 * after login is switched on. Existing users are never touched.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountSeeder implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminAccountProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        String password = properties.password();
        boolean generated = password == null || password.isBlank();
        if (generated) {
            byte[] bytes = new byte[12];
            new SecureRandom().nextBytes(bytes);
            password = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }

        AppUser admin = new AppUser();
        admin.setUsername(properties.username());
        admin.setFullName(properties.fullName());
        admin.setRole(UserRole.ADMIN);
        admin.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(admin);

        if (generated) {
            log.warn("""

                    ==========================================================
                    Created admin user '{}' with a generated password: {}
                    Log in and change it (top-right menu > Change password).
                    Set SRMS_ADMIN_PASSWORD to choose it yourself next time.
                    ==========================================================""", admin.getUsername(), password);
        } else {
            log.info("Created admin user '{}' from SRMS_ADMIN_PASSWORD", admin.getUsername());
        }
    }
}
