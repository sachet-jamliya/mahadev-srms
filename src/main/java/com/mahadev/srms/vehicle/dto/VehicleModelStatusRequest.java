package com.mahadev.srms.vehicle.dto;

import jakarta.validation.constraints.NotNull;

public record VehicleModelStatusRequest(@NotNull Boolean active) {
}
