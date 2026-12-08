package com.mahadev.srms.vehicle.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A scooter model the showroom sells, onboarded once. Its specs, price and warranty are copied into each
 * {@link CustomerVehicle} when sold, so later edits here never change scooters already sold.
 */
@Entity
@Table(name = "vehicle_models")
@Getter
@Setter
@NoArgsConstructor
public class VehicleModel extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private VehicleCategory category = VehicleCategory.RTO;

    @Convert(converter = ColourListConverter.class)
    @Column(length = 1000)
    private List<String> colours = new ArrayList<>();

    @Convert(converter = SpeedModesConverter.class)
    @Column(length = 40)
    private Set<SpeedMode> speedModes = EnumSet.noneOf(SpeedMode.class);

    // Battery and drive
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private BatteryType batteryType;

    @Column(precision = 5, scale = 2)
    private BigDecimal batteryCapacityKwh;

    private Integer batteryVoltage;

    private Integer motorPowerWatts;

    private Integer rangeKm;

    private Integer topSpeedKmph;

    // Price and warranty
    @Column(precision = 12, scale = 2)
    private BigDecimal exShowroomPrice;

    /** Vehicle warranty length; the sold scooter's end date is purchase date + this many months. */
    private Integer vehicleWarrantyMonths;

    private Integer batteryWarrantyMonths;

    /** Inactive models are kept for history but can't be chosen for new sales. */
    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 1000)
    private String remarks;
}
