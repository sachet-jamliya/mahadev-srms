package com.mahadev.srms.auth.dto;

import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.employee.entity.Employee;

import java.time.Instant;

/** A login as shown to the owner; never includes the password hash. */
public record UserResponse(
        Long id,
        String username,
        String fullName,
        UserRole role,
        boolean active,
        /** True while locked after too many wrong passwords. */
        boolean locked,
        Instant lastLoginAt,
        Long employeeId,
        String employeeCode,
        String employeeName) {

    public static UserResponse of(AppUser u) {
        Employee e = u.getEmployee();
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.isActive(),
                u.isLockedAt(Instant.now()), u.getLastLoginAt(), e == null ? null : e.getId(),
                e == null ? null : e.getEmployeeCode(), e == null ? null : e.getFullName());
    }
}
