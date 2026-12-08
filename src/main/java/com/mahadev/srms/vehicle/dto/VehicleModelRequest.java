package com.mahadev.srms.vehicle.dto;

import com.mahadev.srms.vehicle.entity.BatteryType;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleCategory;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Onboards or fully replaces a scooter model. */
public record VehicleModelRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull VehicleCategory category,
        @Size(max = 30) List<@Size(max = 50) @Pattern(regexp = "[^\\n\\r]*", message = "must be on one line") String> colours,
        Set<SpeedMode> speedModes,
        BatteryType batteryType,
        @DecimalMin(value = "0.1") @DecimalMax(value = "100") BigDecimal batteryCapacityKwh,
        @Min(12) @Max(150) Integer batteryVoltage,
        @Min(100) @Max(20000) Integer motorPowerWatts,
        @Min(1) @Max(1000) Integer rangeKm,
        @Min(1) @Max(200) Integer topSpeedKmph,
        @DecimalMin(value = "0") BigDecimal exShowroomPrice,
        @Min(0) @Max(240) Integer vehicleWarrantyMonths,
        @Min(0) @Max(240) Integer batteryWarrantyMonths,
        @Size(max = 1000) String remarks
) {
}
