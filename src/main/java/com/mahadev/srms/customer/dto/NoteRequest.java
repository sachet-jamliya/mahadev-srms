package com.mahadev.srms.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank @Size(max = 2000) String content,
        @Size(max = 100) String createdBy
) {
}
