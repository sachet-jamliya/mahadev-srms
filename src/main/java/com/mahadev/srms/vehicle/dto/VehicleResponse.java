package com.mahadev.srms.vehicle.dto;

import com.mahadev.srms.vehicle.entity.BatteryType;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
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
        /** The uploaded insurance policy copy (PDF), or null if none. */
        InsuranceCopy insuranceCopy,
        VehicleStatus status,
        String remarks,
        CustomerVehicle.SoldBy soldBy,
        Instant createdAt,
        Instant updatedAt
) {

    /** The same scooter without what it was sold for and its insurance papers, for users who only service it. */
    public VehicleResponse forWorkshop() {
        return new VehicleResponse(id, owner, vehicleModelId, modelName, color, manufactureYear, category, speedModes,
                chassisNumber, motorNumber, registrationNumber, keyNumber, batteryNumber, batteryType,
                batteryCapacityKwh, batteryVoltage, chargerNumber, motorPowerWatts, rangeKm, topSpeedKmph, purchaseDate,
                deliveryDate, null, null, null, vehicleWarrantyUntil, batteryWarrantyUntil, null, null, null, null,
                status, remarks, soldBy, createdAt, updatedAt);
    }

    /**
     * Uploaded insurance copy; {@code url} downloads it as {@code fileName} (add {@code ?inline=true} to open it in the
     * browser). {@code originalFileName} is the name it had on the uploader's device.
     */
    public record InsuranceCopy(String fileName, String originalFileName, long size, Instant uploadedAt, String url) {
    }

    /** Just enough about the owner to show and link them from a vehicle list. */
    public record OwnerSummary(Long id, String customerCode, String fullName, String primaryMobile) {
    }
}
