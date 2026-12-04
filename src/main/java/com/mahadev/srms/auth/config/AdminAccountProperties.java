package com.mahadev.srms.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The first admin account, created only when the user table is empty.
 * If no password is configured, a random one is generated and written to the log once.
 */
@ConfigurationProperties(prefix = "srms.admin")
public record AdminAccountProperties(String username, String fullName, String password) {

    public AdminAccountProperties {
        username = username == null || username.isBlank() ? "admin" : username.trim();
        fullName = fullName == null || fullName.isBlank() ? "Administrator" : fullName.trim();
    }
}
