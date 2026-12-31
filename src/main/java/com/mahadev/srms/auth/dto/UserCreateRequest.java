package com.mahadev.srms.auth.dto;

import com.mahadev.srms.auth.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A new login. {@code employeeId} is optional; each employee can have one login. */
public record UserCreateRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,50}", message = "must be 3 to 50 letters, digits, dots, dashes or underscores")
        String username,
        @NotBlank @Size(max = 100) String fullName,
        @NotNull UserRole role,
        Long employeeId,
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password) {
}
