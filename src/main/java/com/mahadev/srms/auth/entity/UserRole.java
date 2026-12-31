package com.mahadev.srms.auth.entity;

import org.springframework.security.core.Authentication;

/** What a user may do. The rules for each role are in {@link com.mahadev.srms.auth.config.SecurityConfig}. */
public enum UserRole {
    /** The owner: everything. */
    ADMIN,
    /** Showroom sales: customers, scooters and invoices; opens service jobs. */
    SALES,
    /** Workshop: service jobs, and looking up scooters for them. */
    MECHANIC;

    public boolean isRoleOf(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> ("ROLE_" + name()).equals(a.getAuthority()));
    }
}
