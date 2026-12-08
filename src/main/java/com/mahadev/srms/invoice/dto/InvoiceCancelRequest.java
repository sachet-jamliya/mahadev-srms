package com.mahadev.srms.invoice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InvoiceCancelRequest(@NotBlank @Size(max = 300) String reason) {
}
