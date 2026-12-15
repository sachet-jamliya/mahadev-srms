package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.vehicle.entity.VehicleCategory;
import com.mahadev.srms.vehicle.entity.VehicleModel;
import com.mahadev.srms.vehicle.repository.VehicleModelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Onboards the showroom's starting models the first time the app runs against an empty model table.
 * Colour names come from Ampere's published line-ups (Dec 2026). Specs, price and warranty are left for staff to
 * fill in from the dealer price list.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleModelSeeder implements ApplicationRunner {

    static final List<String> NEXUS = List.of("Zanskar Aqua", "Lunar White", "Indian Red", "Steel Grey");
    static final List<String> MAGNUS_G_MAX = List.of("Monsoon Blue", "Matcha Green", "Cinnamon Copper");

    private final VehicleModelRepository modelRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long existing = modelRepository.count();
        if (existing > 0) {
            log.debug("Skipping model seeding; {} vehicle model(s) already exist", existing);
            return;
        }
        List<VehicleModel> models = List.of(
                model("Ampere Nexus Non-IoT", VehicleCategory.RTO, NEXUS),
                model("Ampere Nexus IoT", VehicleCategory.RTO, NEXUS),
                model("Magnus G Max Non-IoT", VehicleCategory.RTO, MAGNUS_G_MAX),
                model("Magnus G Max IoT", VehicleCategory.RTO, MAGNUS_G_MAX),
                model("Magnus Neo", VehicleCategory.RTO, List.of("Ocean Blue", "Glossy Black", "Galactic Grey",
                        "Metallic Red", "Glacial White", "Matcha Green", "Mystic Mauve", "Butter Yellow")),
                model("Reo", VehicleCategory.NON_RTO, List.of("Glossy Red", "Glossy Blue", "Glossy White",
                        "Glossy Black", "Aqua Metallic", "Dark Grey", "Pastel Purple", "Warm White")));
        modelRepository.saveAll(models);
        log.info("Onboarded {} starting vehicle models", models.size());
    }

    private static VehicleModel model(String name, VehicleCategory category, List<String> colours) {
        VehicleModel model = new VehicleModel();
        model.setName(name);
        model.setCategory(category);
        model.setColours(new ArrayList<>(colours));
        return model;
    }
}
