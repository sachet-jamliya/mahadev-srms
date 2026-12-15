package com.mahadev.srms.vehicle.dto;

import com.mahadev.srms.vehicle.entity.BatteryType;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleCategory;
import com.mahadev.srms.vehicle.entity.VehicleStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Adds or fully replaces a customer's scooter. Non-RTO scooters cannot carry a registration number. Identity numbers are stored upper-case with spaces and
 * hyphens removed, so "MP 09 AB 1234" and "mp09ab1234" are the same registration.
 */
public record VehicleRequest(
        /** An onboarded model; the UI pre-fills the fields below from it, and they can be changed per scooter. */
        @NotNull Long vehicleModelId,
        @Size(max = 50) String color,
        @Min(2000) @Max(2100) Integer manufactureYear,
        @NotNull VehicleCategory category,
        Set<SpeedMode> speedModes,

        @NotBlank @Pattern(regexp = VehiclePatterns.IDENTITY, message = "must be 5-30 letters or digits") String chassisNumber,
        @NotBlank @Pattern(regexp = VehiclePatterns.IDENTITY, message = "must be 5-30 letters or digits") String motorNumber,
        @Pattern(regexp = VehiclePatterns.REGISTRATION, message = VehiclePatterns.REGISTRATION_MESSAGE) String registrationNumber,
        @Size(max = 30) String keyNumber,

        @Size(max = 40) String batteryNumber,
        BatteryType batteryType,
        @DecimalMin(value = "0.1") @DecimalMax(value = "100") BigDecimal batteryCapacityKwh,
        @Min(12) @Max(150) Integer batteryVoltage,
        @Size(max = 40) String chargerNumber,
        @Min(100) @Max(20000) Integer motorPowerWatts,
        @Min(1) @Max(1000) Integer rangeKm,
        @Min(1) @Max(200) Integer topSpeedKmph,

        /** For a scooter bought elsewhere (service only), the approximate purchase date is enough. */
        @NotNull @PastOrPresent LocalDate purchaseDate,
        LocalDate deliveryDate,
        @Size(max = 50) String invoiceNumber,
        @DecimalMin(value = "0") BigDecimal exShowroomPrice,
        @DecimalMin(value = "0") BigDecimal onRoadPrice,

        LocalDate vehicleWarrantyUntil,
        LocalDate batteryWarrantyUntil,
        @Size(max = 100) String insuranceProvider,
        @Size(max = 50) String insurancePolicyNumber,
        LocalDate insuranceValidUntil,

        VehicleStatus status,
        @Size(max = 1000) String remarks,
        /** Defaults to MAHADEV_EV. */
        CustomerVehicle.SoldBy soldBy
) {
}
