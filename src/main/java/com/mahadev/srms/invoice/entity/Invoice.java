package com.mahadev.srms.invoice.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Tax invoice for one scooter sale. Customer and vehicle details are copied in when it is issued, so the printed
 * invoice never changes if the customer or scooter is edited later. Invoices are cancelled, never deleted.
 */
@Entity
@Table(name = "invoices", indexes = {
        @Index(name = "idx_invoices_customer", columnList = "customer_id"),
        @Index(name = "idx_invoices_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_invoices_date", columnList = "invoiceDate")})
@Getter
@Setter
@NoArgsConstructor
public class Invoice extends BaseEntity {

    /** e.g. MEV/2026-27/0001 */
    @Column(nullable = false, unique = true, length = 30)
    private String invoiceNumber;

    @Column(nullable = false)
    private LocalDate invoiceDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private CustomerVehicle vehicle;

    // Customer, as at issue
    @Column(nullable = false, length = 20) private String customerCode;
    @Column(nullable = false, length = 150) private String customerName;
    @Column(length = 30) private String relationLabel;          // "S/O, D/O" or "W/O"
    @Column(length = 150) private String relativeName;
    @Column(nullable = false, length = 15) private String customerMobile;
    @Column(length = 150) private String customerEmail;
    @Column(length = 200) private String businessName;
    @Column(length = 15) private String customerGstin;
    @Column(length = 600) private String billingAddress;

    // Vehicle, as at issue
    @Column(nullable = false, length = 100) private String modelName;
    @Column(length = 50) private String color;
    @Column(length = 10) private String vehicleCategory;
    private Integer manufactureYear;
    @Column(nullable = false, length = 30) private String chassisNumber;
    @Column(nullable = false, length = 30) private String motorNumber;
    @Column(length = 40) private String batteryNumber;
    @Column(length = 40) private String chargerNumber;
    @Column(length = 20) private String registrationNumber;
    @Column(length = 120) private String batteryDescription;   // e.g. "LFP, 3.00 kWh, 51 V"
    private Integer motorPowerWatts;
    private LocalDate vehicleWarrantyUntil;
    private LocalDate batteryWarrantyUntil;
    /** The scooter's insurance policy number when the invoice was issued; null on older invoices. */
    @Column(length = 60) private String insurancePolicyNumber;

    // Amounts (rupees). The ex-showroom price includes GST; taxable value and CGST/SGST are worked out from it.
    // Since the RTO/customer copies, only the ex-showroom and on-road prices are entered: the other charges stay 0
    // and the grand total is the on-road price. Older invoices keep their itemised charges.
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal exShowroomPrice;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal gstRate;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal taxableValue;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal cgstAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal sgstAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal registrationCharges = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal insuranceAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal accessoriesAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal discount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal grandTotal;
    /** On-road price agreed with the customer, printed on the customer copy. Null on invoices issued before it existed. */
    @Column(precision = 12, scale = 2) private BigDecimal onRoadPrice;

    /** The sales executive who sold the scooter, if recorded. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sold_by_employee_id")
    private Employee soldBy;
    /** The seller's name as at issue, so the record reads the same if the employee is renamed. */
    @Column(length = 150) private String soldByName;

    @Column(length = 30) private String paymentMode;
    @Column(length = 500) private String remarks;

    private Instant cancelledAt;
    @Column(length = 300) private String cancelReason;

    /** Policy number printed on the bills: as issued, or for older invoices the scooter's current one. */
    public String policyNumber() {
        return insurancePolicyNumber != null ? insurancePolicyNumber : vehicle.getInsurancePolicyNumber();
    }

    /** The customer copy's price: the on-road price, or for older invoices their grand total. */
    public BigDecimal customerPrice() {
        return onRoadPrice != null ? onRoadPrice : grandTotal;
    }
}
