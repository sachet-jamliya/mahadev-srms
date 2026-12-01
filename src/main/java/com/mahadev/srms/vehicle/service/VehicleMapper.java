package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.entity.SpeedMode;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

final class VehicleMapper {

    private VehicleMapper() {
    }

    static VehicleResponse toResponse(CustomerVehicle v) {
        Customer c = v.getCustomer();
        return new VehicleResponse(
                v.getId(),
                new VehicleResponse.OwnerSummary(c.getId(), c.getCustomerCode(), c.getFullName(), c.getPrimaryMobile()),
                v.getVehicleModel() == null ? null : v.getVehicleModel().getId(), v.getModelName(), v.getColor(), v.getManufactureYear(), v.getCategory(),
                speedModes(v),
                v.getChassisNumber(), v.getMotorNumber(), v.getRegistrationNumber(), v.getKeyNumber(),
                v.getBatteryNumber(), v.getBatteryType(), v.getBatteryCapacityKwh(), v.getBatteryVoltage(),
                v.getChargerNumber(), v.getMotorPowerWatts(), v.getRangeKm(), v.getTopSpeedKmph(),
                v.getPurchaseDate(), v.getDeliveryDate(), v.getInvoiceNumber(), v.getExShowroomPrice(), v.getOnRoadPrice(),
                v.getVehicleWarrantyUntil(), v.getBatteryWarrantyUntil(),
                v.getInsuranceProvider(), v.getInsurancePolicyNumber(), v.getInsuranceValidUntil(),
                v.getStatus(), v.getRemarks(), v.getCreatedAt(), v.getUpdatedAt());
    }

    /** Copy in ECONOMY, CITY, POWER order so the JSON is stable. */
    private static Set<SpeedMode> speedModes(CustomerVehicle v) {
        EnumSet<SpeedMode> modes = EnumSet.noneOf(SpeedMode.class);
        if (v.getSpeedModes() != null) {
            modes.addAll(v.getSpeedModes());
        }
        return Collections.unmodifiableSet(modes);
    }

    /** Trims text and turns blanks into null. */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
