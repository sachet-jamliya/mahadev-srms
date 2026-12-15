package com.mahadev.srms.dashboard.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Everything the dashboard home page shows, in one response. */
public record DashboardResponse(
        LocalDate today,
        DashboardRange range,
        Period period,
        Period previousPeriod,
        Kpis kpis,
        Attention attention,
        String financialYear,
        List<MonthSales> monthlySales,
        List<ModelSales> topModels,
        List<RecentActivity> recentActivity,
        Workshop service) {

    public record Period(LocalDate from, LocalDate to) {
    }

    /** Figures for the chosen period and the one before it (issued invoices only). */
    public record Kpis(long vehiclesSold, long vehiclesSoldPrevious,
                       BigDecimal salesValue, BigDecimal salesValuePrevious,
                       long newCustomers, long newCustomersPrevious,
                       long vehiclesOnRoad) {
    }

    /** Things to act on; each list holds at most a few items, {@code count} is the full number. */
    public record Attention(int windowDays,
                            AttentionList insuranceExpiring,
                            AttentionList warrantyEnding,
                            AttentionList missingKyc,
                            AttentionList notInvoiced) {
    }

    public record AttentionList(long count, List<AttentionItem> items) {
    }

    /**
     * One customer or scooter that needs attention. {@code vehicleId}, {@code vehicle} and {@code date} are null for
     * customer-only items (missing KYC); {@code detail} says what is due, e.g. "Battery warranty".
     */
    public record AttentionItem(Long customerId, String customerCode, String customerName, String mobile,
                                Long vehicleId, String vehicle, LocalDate date, String detail) {
    }

    /**
     * The workshop: jobs in it now, jobs past their promised date, what was delivered and earned in the chosen
     * period (labour + parts of delivered jobs, no GST), and free services coming due.
     */
    public record Workshop(long open, long inProgress, long ready,
                           long overdueCount, List<JobItem> overdue,
                           long delivered, long deliveredPrevious,
                           BigDecimal revenue, BigDecimal revenuePrevious,
                           AttentionList freeServicesDue) {
    }

    /** A job still in the workshop; {@code promisedDate} is when it was promised back. */
    public record JobItem(Long jobId, String jobNumber, String status, Long customerId, String customerName, String mobile,
                          Long vehicleId, String vehicle, LocalDate promisedDate) {
    }

    /** Issued invoices in one month of the financial year; {@code month} is "2026-04". */
    public record MonthSales(String month, long count, BigDecimal value) {
    }

    public record ModelSales(String modelName, long count) {
    }

    public record RecentActivity(Long customerId, String customerCode, String customerName, String activityType,
                                 String description, Instant occurredAt) {
    }
}
