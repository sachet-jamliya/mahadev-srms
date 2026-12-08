package com.mahadev.srms.vehicle.dto;

/** One scooter's insurance copy, for the customer list's download column. */
public record InsuranceCopyLink(Long vehicleId, String modelName, String chassisNumber, String fileName, String url) {
}
