package com.mahadev.srms.workshop.dto;

import com.mahadev.srms.customer.dto.CustomerCreateRequest;
import com.mahadev.srms.vehicle.dto.VehicleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * A walk-in scooter that is not in the system yet: adds it (and, without {@code customerId}, its new owner) and opens
 * the job in one step. Either {@code customerId} or {@code customer} is given.
 */
public record QuickServiceJobRequest(
        Long customerId,
        @Valid CustomerCreateRequest customer,
        @Valid @NotNull VehicleRequest vehicle,
        @Valid @NotNull ServiceJobRequest job
) {
}
