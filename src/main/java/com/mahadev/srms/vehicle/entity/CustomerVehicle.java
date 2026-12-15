package com.mahadev.srms.vehicle.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import com.mahadev.srms.customer.entity.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

/** An electric scooter bought by a customer, with its identity, battery, warranty and insurance details. */
@Entity
@Table(name = "customer_vehicles", indexes = @Index(name = "idx_customer_vehicles_customer", columnList = "customer_id"))
@Getter
@Setter
@NoArgsConstructor
public class CustomerVehicle extends BaseEntity {

    /** Who sold the scooter. The showroom also services Ampere scooters bought elsewhere. */
    public enum SoldBy {
        /** Sold by this showroom: invoiced here, gets the free services. */
        MAHADEV_EV,
        /** Bought elsewhere and brought in for service only. */
        OUTSIDE
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // Model. The scooter keeps the model's name and specs as they were when sold; see VehicleModel.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_model_id")
    private VehicleModel vehicleModel;

    /** Null only on rows saved before this column existed; VehicleSoldByBackfill fills those in at start-up. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 12)
    private SoldBy soldBy = SoldBy.MAHADEV_EV;

    @Column(name = "model", nullable = false, length = 100)
    private String modelName;

    /** Usually one of the model's colours, but any colour may be typed. */
    @Column(length = 50)
    private String color;

    private Integer manufactureYear;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private VehicleCategory category = VehicleCategory.RTO;

    @Convert(converter = SpeedModesConverter.class)
    @Column(length = 40)
    private Set<SpeedMode> speedModes = EnumSet.noneOf(SpeedMode.class);

    // Identity numbers
    @Column(nullable = false, unique = true, length = 30)
    private String chassisNumber;

    @Column(nullable = false, unique = true, length = 30)
    private String motorNumber;

    @Column(unique = true, length = 20)
    private String registrationNumber;

    @Column(length = 30)
    private String keyNumber;

    // Battery and drive
    @Column(unique = true, length = 40)
    private String batteryNumber;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private BatteryType batteryType;

    @Column(precision = 5, scale = 2)
    private BigDecimal batteryCapacityKwh;

    private Integer batteryVoltage;

    @Column(length = 40)
    private String chargerNumber;

    private Integer motorPowerWatts;

    private Integer rangeKm;

    private Integer topSpeedKmph;

    // Purchase
    @Column(nullable = false)
    private LocalDate purchaseDate;

    private LocalDate deliveryDate;

    @Column(length = 50)
    private String invoiceNumber;

    @Column(precision = 12, scale = 2)
    private BigDecimal exShowroomPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal onRoadPrice;

    // Warranty and insurance
    private LocalDate vehicleWarrantyUntil;

    private LocalDate batteryWarrantyUntil;

    @Column(length = 100)
    private String insuranceProvider;

    @Column(length = 50)
    private String insurancePolicyNumber;

    private LocalDate insuranceValidUntil;

    /**
     * The customer's insurance policy copy (PDF): its path in document storage, e.g.
     * "CUST-0001/CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163110.pdf". Replaces the older, 60-character
     * insurance_copy_stored_name column, whose values {@code StoredFileNameMigration} moves here.
     */
    @Column(name = "insurance_copy_path", length = 255)
    private String insuranceCopyStoredName;

    @Column(length = 255)
    private String insuranceCopyFileName;

    private Long insuranceCopyFileSize;

    private Instant insuranceCopyUploadedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private VehicleStatus status = VehicleStatus.ACTIVE;

    @Column(length = 1000)
    private String remarks;

    public boolean soldByMahadevEv() {
        return soldBy != SoldBy.OUTSIDE;
    }
}
