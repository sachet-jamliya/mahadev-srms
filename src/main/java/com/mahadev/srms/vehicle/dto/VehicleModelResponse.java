package com.mahadev.srms.vehicle.dto;

import com.mahadev.srms.vehicle.entity.BatteryType;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record VehicleModelResponse(
        Long id,
        String name,
        VehicleCategory category,
        List<String> colours,
        Set<SpeedMode> speedModes,
        BatteryType batteryType,
        BigDecimal batteryCapacityKwh,
        Integer batteryVoltage,
        Integer motorPowerWatts,
        Integer rangeKm,
        Integer topSpeedKmph,
        BigDecimal exShowroomPrice,
        Integer vehicleWarrantyMonths,
        Integer batteryWarrantyMonths,
        boolean active,
        String remarks,
        /** How many customer scooters reference this model. */
        long scootersSold,
        Instant createdAt,
        Instant updatedAt
) {
}
