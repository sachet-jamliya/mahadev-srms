package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.CustomerStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CustomerStatusRequest(
        @NotNull CustomerStatus status,
        @Size(max = 300) String reason
) {
}
