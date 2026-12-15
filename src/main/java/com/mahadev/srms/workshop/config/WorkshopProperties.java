package com.mahadev.srms.workshop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * Workshop rules (srms.workshop.* in application.properties).
 *
 * @param freeServiceMonths       when each free service falls due, in months after purchase (scooters sold by
 *                                Mahadev EV only); 1,3,6 = three free services
 * @param freeServiceLabourCharge usual labour charge on a free service, filled in when none is entered
 */
@ConfigurationProperties("srms.workshop")
public record WorkshopProperties(List<Integer> freeServiceMonths, BigDecimal freeServiceLabourCharge) {

    public WorkshopProperties {
        freeServiceMonths = freeServiceMonths == null ? List.of(1, 3, 6) : List.copyOf(freeServiceMonths);
        freeServiceLabourCharge = freeServiceLabourCharge == null ? new BigDecimal("450.00") : freeServiceLabourCharge;
    }

    public int freeServiceCount() {
        return freeServiceMonths.size();
    }
}
