package com.mahadev.srms.workshop.dto;

import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.workshop.entity.ServiceJob;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record ServiceJobResponse(
        Long id,
        String jobNumber,
        ServiceJob.Status status,
        /** Statuses this job can be moved to now. */
        Set<ServiceJob.Status> nextStatuses,
        ServiceJob.Type type,
        Integer freeServiceNumber,
        LocalDate dateIn,
        Integer odometerKm,
        String complaints,
        String workDone,
        String mechanicName,
        /** Employee id when the mechanic was picked from the employee list. */
        Long mechanicId,
        LocalDate promisedDate,
        BigDecimal labourCharge,
        List<Part> parts,
        /** Sum of the parts (warranty parts count as 0). */
        BigDecimal partsTotal,
        /** Labour + parts; no GST on service. */
        BigDecimal totalAmount,
        Instant readyAt,
        Instant deliveredAt,
        Instant cancelledAt,
        String cancelReason,
        Owner customer,
        Scooter vehicle,
        String jobCardPdfUrl,
        /** Service bill PDF; null until the job is ready. */
        String billPdfUrl,
        Instant createdAt
) {

    public record Part(Long id, String name, String partNumber, int quantity, BigDecimal unitPrice, boolean underWarranty,
                       BigDecimal amount) {
    }

    public record Owner(Long id, String customerCode, String fullName, String primaryMobile) {
    }

    public record Scooter(Long id, String modelName, String color, String chassisNumber, String registrationNumber,
                          CustomerVehicle.SoldBy soldBy) {
    }
}
