package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.vehicle.dto.VehicleModelRequest;
import com.mahadev.srms.vehicle.dto.VehicleModelResponse;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleModel;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import com.mahadev.srms.vehicle.repository.VehicleModelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Onboarding and upkeep of the scooter models the showroom sells. */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleModelService {

    private final VehicleModelRepository modelRepository;
    private final CustomerVehicleRepository vehicleRepository;

    @Transactional(readOnly = true)
    public List<VehicleModelResponse> list(boolean activeOnly) {
        log.debug("Listing vehicle models, active only {}", activeOnly);
        List<VehicleModel> models = activeOnly
                ? modelRepository.findByActiveTrueOrderByNameAsc()
                : modelRepository.findAllByOrderByNameAsc();
        Map<Long, Long> sold = vehicleRepository.countByModel().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        log.debug("Found {} vehicle model(s)", models.size());
        return models.stream().map(m -> toResponse(m, sold.getOrDefault(m.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public VehicleModelResponse get(Long id) {
        log.debug("Loading vehicle model {}", id);
        VehicleModel model = getEntity(id);
        return toResponse(model, vehicleRepository.countByVehicleModelId(id));
    }

    @Transactional
    public VehicleModelResponse create(VehicleModelRequest request) {
        VehicleModel model = new VehicleModel();
        apply(model, request);
        model = modelRepository.save(model);
        log.info("Vehicle model {} ({}) onboarded", model.getId(), model.getName());
        return toResponse(model, 0);
    }

    @Transactional
    public VehicleModelResponse update(Long id, VehicleModelRequest request) {
        VehicleModel model = getEntity(id);
        apply(model, request);
        log.info("Vehicle model {} ({}) updated", id, model.getName());
        return toResponse(model, vehicleRepository.countByVehicleModelId(id));
    }

    /** Models are never deleted once onboarded; deactivating hides them from new sales. */
    @Transactional
    public VehicleModelResponse setActive(Long id, boolean active) {
        VehicleModel model = getEntity(id);
        model.setActive(active);
        log.info("Vehicle model {} ({}) {}", id, model.getName(), active ? "activated" : "deactivated");
        return toResponse(model, vehicleRepository.countByVehicleModelId(id));
    }

    @Transactional(readOnly = true)
    public VehicleModel getEntity(Long id) {
        return modelRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Vehicle model", id));
    }

    private void apply(VehicleModel m, VehicleModelRequest r) {
        String name = r.name().trim().replaceAll("\\s+", " ");
        if (modelRepository.existsByNameIgnoreCaseAndIdNot(name, m.getId() == null ? -1L : m.getId())) {
            throw new DuplicateResourceException("A model named " + name + " already exists");
        }
        m.setName(name);
        m.setCategory(r.category());
        m.setColours(cleanColours(r.colours()));
        m.setSpeedModes(r.speedModes() == null || r.speedModes().isEmpty()
                ? EnumSet.noneOf(SpeedMode.class) : EnumSet.copyOf(r.speedModes()));
        m.setBatteryType(r.batteryType());
        m.setBatteryCapacityKwh(r.batteryCapacityKwh());
        m.setBatteryVoltage(r.batteryVoltage());
        m.setMotorPowerWatts(r.motorPowerWatts());
        m.setRangeKm(r.rangeKm());
        m.setTopSpeedKmph(r.topSpeedKmph());
        m.setExShowroomPrice(r.exShowroomPrice());
        m.setVehicleWarrantyMonths(r.vehicleWarrantyMonths());
        m.setBatteryWarrantyMonths(r.batteryWarrantyMonths());
        m.setRemarks(VehicleMapper.clean(r.remarks()));
    }

    /** Trims, drops blanks and case-insensitive duplicates, keeps the order staff entered. */
    private static List<String> cleanColours(List<String> colours) {
        if (colours == null) {
            return new ArrayList<>();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String colour : colours) {
            String cleaned = VehicleMapper.clean(colour);
            if (cleaned != null) {
                cleaned = cleaned.replaceAll("\\s+", " ");
                unique.putIfAbsent(cleaned.toLowerCase(Locale.ROOT), cleaned);
            }
        }
        return new ArrayList<>(unique.values());
    }

    static VehicleModelResponse toResponse(VehicleModel m, long scootersSold) {
        EnumSet<SpeedMode> modes = EnumSet.noneOf(SpeedMode.class);
        if (m.getSpeedModes() != null) {
            modes.addAll(m.getSpeedModes());
        }
        return new VehicleModelResponse(m.getId(), m.getName(), m.getCategory(), List.copyOf(m.getColours()), modes,
                m.getBatteryType(), m.getBatteryCapacityKwh(), m.getBatteryVoltage(), m.getMotorPowerWatts(),
                m.getRangeKm(), m.getTopSpeedKmph(), m.getExShowroomPrice(), m.getVehicleWarrantyMonths(),
                m.getBatteryWarrantyMonths(), m.isActive(), m.getRemarks(), scootersSold,
                m.getCreatedAt(), m.getUpdatedAt());
    }
}
