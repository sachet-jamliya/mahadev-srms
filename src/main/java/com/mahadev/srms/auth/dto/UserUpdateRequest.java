package com.mahadev.srms.auth.dto;

import com.mahadev.srms.auth.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Changes a login. The username is fixed; the password has its own request. */
public record UserUpdateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull UserRole role,
        Long employeeId,
        @NotNull Boolean active) {
}
