package com.mahadev.srms.workshop.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** One visit of a scooter to the workshop (a job card), from the day it comes in until it is delivered back. */
@Entity
@Table(name = "service_jobs", indexes = {
        @Index(name = "idx_service_jobs_customer", columnList = "customer_id"),
        @Index(name = "idx_service_jobs_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_service_jobs_status", columnList = "status"),
        @Index(name = "idx_service_jobs_date_in", columnList = "dateIn")})
@Getter
@Setter
@NoArgsConstructor
public class ServiceJob extends BaseEntity {

    public enum Type {
        /** One of the free services of a scooter sold by Mahadev EV (labour is charged, usually the free-service rate). */
        FREE_SERVICE,
        PAID_SERVICE,
        REPAIR,
        WARRANTY_CLAIM,
        ACCIDENT
    }

    public enum Status {
        OPEN, IN_PROGRESS, READY, DELIVERED, CANCELLED;

        /** Allowed next steps; DELIVERED and CANCELLED are final. */
        public Set<Status> next() {
            return switch (this) {
                case OPEN -> Set.of(IN_PROGRESS, READY, CANCELLED);
                case IN_PROGRESS -> Set.of(OPEN, READY, CANCELLED);
                case READY -> Set.of(IN_PROGRESS, DELIVERED, CANCELLED);
                case DELIVERED, CANCELLED -> Set.of();
            };
        }

        /** Still in the workshop (not delivered or cancelled). */
        public boolean active() {
            return this != DELIVERED && this != CANCELLED;
        }
    }

    /** e.g. SRV/2026-27/0001 */
    @Column(nullable = false, unique = true, length = 30)
    private String jobNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private CustomerVehicle vehicle;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Type type;

    /** 1, 2, 3… for a FREE_SERVICE job, otherwise null. */
    private Integer freeServiceNumber;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private Status status = Status.OPEN;

    /** Day the scooter came in. */
    @Column(nullable = false)
    private LocalDate dateIn;

    private Integer odometerKm;

    /** What the customer reported. */
    @Column(nullable = false, length = 1000)
    private String complaints;

    /** What the mechanic did. */
    @Column(length = 2000)
    private String workDone;

    /** The mechanic's name: an employee's name when {@link #mechanic} is set, or typed in (older jobs). */
    @Column(length = 100)
    private String mechanicName;

    /** The employee who works on the job, if picked from the employee list. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_employee_id")
    private Employee mechanic;

    private LocalDate promisedDate;

    /** Entered per job; a free service starts at srms.workshop.free-service-labour-charge. No GST. */
    @Column(precision = 10, scale = 2)
    private BigDecimal labourCharge;

    private Instant readyAt;

    private Instant deliveredAt;

    private Instant cancelledAt;

    @Column(length = 300)
    private String cancelReason;

    /** Parts fitted, in job card order. */
    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo")
    @BatchSize(size = 50)
    private List<ServiceJobPart> parts = new ArrayList<>();

    /** Sum of the part amounts (warranty parts are 0). */
    public BigDecimal partsTotal() {
        return parts.stream().map(ServiceJobPart::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Labour + parts. No GST on service. */
    public BigDecimal totalAmount() {
        return (labourCharge == null ? BigDecimal.ZERO : labourCharge).add(partsTotal());
    }
}
