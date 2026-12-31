package com.mahadev.srms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The owner setting a new password for someone who forgot theirs. */
public record ResetPasswordRequest(
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String newPassword) {
}
