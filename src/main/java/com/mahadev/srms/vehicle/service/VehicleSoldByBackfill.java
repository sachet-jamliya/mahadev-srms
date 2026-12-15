package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scooters saved before "Sold by" existed have no value in that column; they were all sold by the showroom.
 * Runs at every start-up and does nothing once they are filled in.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleSoldByBackfill implements ApplicationRunner {

    private final EntityManager em;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int updated = em.createQuery("update CustomerVehicle v set v.soldBy = :soldBy where v.soldBy is null")
                .setParameter("soldBy", CustomerVehicle.SoldBy.MAHADEV_EV)
                .executeUpdate();
        if (updated > 0) {
            log.info("Marked {} existing scooter(s) as sold by Mahadev EV", updated);
        } else {
            log.debug("Sold-by backfill: every scooter already has a value; nothing to do");
        }
    }
}
