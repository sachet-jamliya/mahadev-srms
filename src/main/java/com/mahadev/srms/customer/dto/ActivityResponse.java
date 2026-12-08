package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.ActivityType;

import java.time.Instant;

public record ActivityResponse(
        Long id,
        ActivityType activityType,
        String description,
        Instant occurredAt,
        String referenceType,
        Long referenceId
) {
}
