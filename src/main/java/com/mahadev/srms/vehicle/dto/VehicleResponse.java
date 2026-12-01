package com.mahadev.srms.vehicle.dto;

import com.mahadev.srms.vehicle.entity.BatteryType;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleCategory;
import com.mahadev.srms.vehicle.entity.VehicleStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

public record VehicleResponse(
        Long id,
        OwnerSummary owner,
        Long vehicleModelId,
        String modelName,
        String color,
        Integer manufactureYear,
        VehicleCategory category,
        Set<SpeedMode> speedModes,
        String chassisNumber,
        String motorNumber,
        String registrationNumber,
        String keyNumber,
        String batteryNumber,
        BatteryType batteryType,
        BigDecimal batteryCapacityKwh,
        Integer batteryVoltage,
        String chargerNumber,
        Integer motorPowerWatts,
        Integer rangeKm,
        Integer topSpeedKmph,
        LocalDate purchaseDate,
        LocalDate deliveryDate,
        String invoiceNumber,
        BigDecimal exShowroomPrice,
        BigDecimal onRoadPrice,
        LocalDate vehicleWarrantyUntil,
        LocalDate batteryWarrantyUntil,
        String insuranceProvider,
        String insurancePolicyNumber,
        LocalDate insuranceValidUntil,
        VehicleStatus status,
        String remarks,
        Instant createdAt,
        Instant updatedAt
) {

    /** Just enough about the owner to show and link them from a vehicle list. */
    public record OwnerSummary(Long id, String customerCode, String fullName, String primaryMobile) {
    }
}
