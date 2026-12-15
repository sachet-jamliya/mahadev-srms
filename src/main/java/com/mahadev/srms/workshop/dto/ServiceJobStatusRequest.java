package com.mahadev.srms.workshop.dto;

import com.mahadev.srms.workshop.entity.ServiceJob;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Moves a job to its next status; {@code reason} is required to cancel. */
public record ServiceJobStatusRequest(@NotNull ServiceJob.Status status, @Size(max = 300) String reason) {
}
