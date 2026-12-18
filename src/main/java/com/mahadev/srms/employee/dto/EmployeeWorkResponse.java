package com.mahadev.srms.employee.dto;

import java.time.LocalDate;
import java.util.List;

/** What an employee has done: scooters sold (issued invoices) and service jobs worked on (not cancelled). */
public record EmployeeWorkResponse(
        long scootersSold,
        long serviceJobs,
        /** The 10 most recent of each. */
        List<Sale> recentSales,
        List<Job> recentJobs
) {
    public record Sale(Long invoiceId, String invoiceNumber, LocalDate invoiceDate, String status, Long customerId,
                       String customerName, String modelName) {
    }

    public record Job(Long jobId, String jobNumber, LocalDate dateIn, String status, String customerName,
                      String modelName) {
    }
}
