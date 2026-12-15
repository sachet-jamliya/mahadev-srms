package com.mahadev.srms.workshop.dto;

import com.mahadev.srms.vehicle.entity.CustomerVehicle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A scooter's standing for the workshop: warranty, free services and whether it is in the workshop right now.
 *
 * @param nextFreeService lowest free service not used yet, or null (none left, or the scooter was bought outside)
 * @param activeJob       the job the scooter is in the workshop for, or null
 */
public record VehicleServiceStatus(
        CustomerVehicle.SoldBy soldBy,
        LocalDate purchaseDate,
        Warranty vehicleWarranty,
        Warranty batteryWarranty,
        List<FreeService> freeServices,
        Integer nextFreeService,
        BigDecimal freeServiceLabourCharge,
        JobLink activeJob
) {

    /** @param validUntil null when not recorded */
    public record Warranty(LocalDate validUntil, boolean valid) {
    }

    /** @param status USED, DUE (due date reached or passed) or UPCOMING */
    public record FreeService(int number, LocalDate dueDate, String status, JobLink job) {
    }

    public record JobLink(Long id, String jobNumber) {
    }
}
