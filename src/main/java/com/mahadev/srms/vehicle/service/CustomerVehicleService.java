package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerStatus;
import com.mahadev.srms.customer.service.CustomerActivityService;
import com.mahadev.srms.customer.service.CustomerService;
import com.mahadev.srms.customer.service.DocumentStorageService;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.invoice.repository.InvoiceRepository;
import com.mahadev.srms.workshop.repository.ServiceJobRepository;
import com.mahadev.srms.vehicle.dto.VehicleRequest;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.entity.SpeedMode;
import com.mahadev.srms.vehicle.entity.VehicleCategory;
import com.mahadev.srms.vehicle.entity.VehicleModel;
import com.mahadev.srms.vehicle.entity.VehicleStatus;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerVehicleService {

    private final CustomerService customerService;
    private final CustomerVehicleRepository vehicleRepository;
    private final CustomerActivityService activityService;
    private final VehicleModelService modelService;
    private final DocumentStorageService storage;
    private final InvoiceRepository invoiceRepository;
    private final ServiceJobRepository serviceJobRepository;

    @Transactional(readOnly = true)
    public List<VehicleResponse> list(Long customerId) {
        log.debug("Listing vehicles of customer {}", customerId);
        customerService.getEntity(customerId);
        List<VehicleResponse> vehicles = vehicleRepository.findByCustomerIdOrderByPurchaseDateDescIdDesc(customerId).stream()
                .map(VehicleMapper::toResponse).toList();
        log.debug("Customer {} has {} vehicle(s)", customerId, vehicles.size());
        return vehicles;
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(Long customerId, Long vehicleId) {
        log.debug("Loading vehicle {} of customer {}", vehicleId, customerId);
        return VehicleMapper.toResponse(find(customerId, vehicleId));
    }

    @Transactional
    public VehicleResponse add(Long customerId, VehicleRequest request) {
        Customer customer = customerService.getEntity(customerId);
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new BusinessRuleException("Customer " + customer.getCustomerCode() + " is inactive; activate them before adding a vehicle");
        }
        CustomerVehicle vehicle = new CustomerVehicle();
        vehicle.setCustomer(customer);
        apply(vehicle, request);
        vehicle = vehicleRepository.save(vehicle);
        activityService.record(customer, ActivityType.VEHICLE_ADDED,
                "Vehicle added: " + describe(vehicle), "VEHICLE", vehicle.getId());
        log.info("Vehicle {} ({}, chassis {}) added for customer {}, sold by {}", vehicle.getId(), vehicle.getModelName(),
                vehicle.getChassisNumber(), customerId, vehicle.getSoldBy());
        return VehicleMapper.toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse update(Long customerId, Long vehicleId, VehicleRequest request) {
        CustomerVehicle vehicle = find(customerId, vehicleId);
        CustomerVehicle.SoldBy soldByBefore = vehicle.getSoldBy();
        apply(vehicle, request);
        activityService.record(vehicle.getCustomer(), ActivityType.VEHICLE_UPDATED,
                "Vehicle updated: " + describe(vehicle), "VEHICLE", vehicle.getId());
        log.info("Vehicle {} ({}, chassis {}) of customer {} updated", vehicleId, vehicle.getModelName(),
                vehicle.getChassisNumber(), customerId);
        if (soldByBefore != vehicle.getSoldBy()) {
            log.info("Vehicle {} sold by changed from {} to {}", vehicleId, soldByBefore, vehicle.getSoldBy());
        }
        return VehicleMapper.toResponse(vehicle);
    }

    @Transactional
    public void delete(Long customerId, Long vehicleId) {
        CustomerVehicle vehicle = find(customerId, vehicleId);
        if (serviceJobRepository.existsByVehicleId(vehicleId)) {
            log.debug("Vehicle {} of customer {} has service jobs; delete refused", vehicleId, customerId);
            throw new BusinessRuleException("This scooter has service jobs, so it cannot be removed; mark it transferred or scrapped instead");
        }
        vehicleRepository.delete(vehicle);
        if (vehicle.getInsuranceCopyStoredName() != null) {
            VehicleInsuranceCopyService.deleteAfterCommit(storage, vehicle.getInsuranceCopyStoredName());
        }
        activityService.record(vehicle.getCustomer(), ActivityType.VEHICLE_REMOVED,
                "Vehicle removed: " + describe(vehicle), "VEHICLE", vehicleId);
        log.info("Vehicle {} ({}, chassis {}) of customer {} deleted", vehicleId, vehicle.getModelName(),
                vehicle.getChassisNumber(), customerId);
    }

    /** Searches every customer's vehicles by chassis, motor, battery or registration number, model, or owner. */
    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> search(String query, VehicleStatus status, Pageable pageable) {
        List<Specification<CustomerVehicle>> filters = new ArrayList<>();
        String text = VehicleMapper.clean(query);
        log.debug("Searching vehicles: text present {} (length {}), status {}, page {}", text != null,
                text == null ? 0 : text.length(), status, pageable);
        if (text != null) {
            filters.add(matchesText(text));
        }
        if (status != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        var page = vehicleRepository.findAll(Specification.allOf(filters), pageable);
        log.debug("Vehicle search found {} of {} match(es)", page.getNumberOfElements(), page.getTotalElements());
        return PageResponse.of(page, VehicleMapper::toResponse);
    }

    private CustomerVehicle find(Long customerId, Long vehicleId) {
        return vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
    }

    private void apply(CustomerVehicle v, VehicleRequest r) {
        Long id = v.getId() == null ? -1L : v.getId();

        String chassis = identity(r.chassisNumber());
        String motor = identity(r.motorNumber());
        String registration = identity(r.registrationNumber());
        String battery = identity(r.batteryNumber());
        if (vehicleRepository.existsByChassisNumberAndIdNot(chassis, id)) {
            throw new DuplicateResourceException("Chassis number " + chassis + " is already registered");
        }
        if (vehicleRepository.existsByMotorNumberAndIdNot(motor, id)) {
            throw new DuplicateResourceException("Motor number " + motor + " is already registered");
        }
        if (registration != null && vehicleRepository.existsByRegistrationNumberAndIdNot(registration, id)) {
            throw new DuplicateResourceException("Registration number " + registration + " is already registered");
        }
        if (battery != null && vehicleRepository.existsByBatteryNumberAndIdNot(battery, id)) {
            throw new DuplicateResourceException("Battery number " + battery + " is already registered");
        }
        if (r.category() == VehicleCategory.NON_RTO && registration != null) {
            throw new BusinessRuleException("Non-RTO scooters are not registered; remove the registration number or choose RTO");
        }
        if (r.deliveryDate() != null && r.deliveryDate().isBefore(r.purchaseDate())) {
            throw new BusinessRuleException("Delivery date cannot be before the purchase date");
        }

        CustomerVehicle.SoldBy soldBy = r.soldBy() == null ? CustomerVehicle.SoldBy.MAHADEV_EV : r.soldBy();
        if (soldBy == CustomerVehicle.SoldBy.OUTSIDE && v.getId() != null
                && invoiceRepository.existsByVehicleIdAndStatus(v.getId(), InvoiceStatus.ISSUED)) {
            throw new BusinessRuleException("This scooter has an invoice from Mahadev EV, so it cannot be marked as bought outside");
        }

        VehicleModel model = modelService.getEntity(r.vehicleModelId());
        boolean sameAsBefore = v.getVehicleModel() != null && v.getVehicleModel().getId().equals(model.getId());
        if (!model.isActive() && !sameAsBefore) {
            log.debug("Vehicle {} cannot use inactive model {}", v.getId(), model.getId());
            throw new BusinessRuleException("Model " + model.getName() + " is no longer sold; activate it or pick another model");
        }
        v.setVehicleModel(model);
        if (!sameAsBefore) {
            v.setModelName(model.getName());
        }
        v.setColor(VehicleMapper.clean(r.color()));
        v.setManufactureYear(r.manufactureYear());
        v.setCategory(r.category());
        v.setSpeedModes(r.speedModes() == null || r.speedModes().isEmpty()
                ? EnumSet.noneOf(SpeedMode.class) : EnumSet.copyOf(r.speedModes()));
        v.setChassisNumber(chassis);
        v.setMotorNumber(motor);
        v.setRegistrationNumber(registration);
        v.setKeyNumber(VehicleMapper.clean(r.keyNumber()));
        v.setBatteryNumber(battery);
        v.setBatteryType(r.batteryType());
        v.setBatteryCapacityKwh(r.batteryCapacityKwh());
        v.setBatteryVoltage(r.batteryVoltage());
        v.setChargerNumber(VehicleMapper.clean(r.chargerNumber()));
        v.setMotorPowerWatts(r.motorPowerWatts());
        v.setRangeKm(r.rangeKm());
        v.setTopSpeedKmph(r.topSpeedKmph());
        v.setPurchaseDate(r.purchaseDate());
        v.setDeliveryDate(r.deliveryDate());
        v.setInvoiceNumber(VehicleMapper.clean(r.invoiceNumber()));
        v.setExShowroomPrice(r.exShowroomPrice());
        v.setOnRoadPrice(r.onRoadPrice());
        v.setVehicleWarrantyUntil(r.vehicleWarrantyUntil());
        v.setBatteryWarrantyUntil(r.batteryWarrantyUntil());
        v.setInsuranceProvider(VehicleMapper.clean(r.insuranceProvider()));
        v.setInsurancePolicyNumber(VehicleMapper.clean(r.insurancePolicyNumber()));
        v.setInsuranceValidUntil(r.insuranceValidUntil());
        v.setStatus(r.status() == null ? VehicleStatus.ACTIVE : r.status());
        v.setRemarks(VehicleMapper.clean(r.remarks()));
        v.setSoldBy(soldBy);
    }

    /** Upper-cases and drops spaces/hyphens so the same number always matches. */
    private static String identity(String value) {
        String cleaned = VehicleMapper.clean(value);
        return cleaned == null ? null : cleaned.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    private static String describe(CustomerVehicle v) {
        return v.getModelName() + " (" + (v.getRegistrationNumber() != null ? v.getRegistrationNumber() : v.getChassisNumber()) + ")";
    }

    private static Specification<CustomerVehicle> matchesText(String text) {
        String like = "%" + text.toLowerCase(Locale.ROOT) + "%";
        String compact = "%" + text.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT) + "%";
        return (root, query, cb) -> {
            var customer = root.join("customer", JoinType.INNER);
            return cb.or(
                    cb.like(cb.lower(root.get("modelName")), like),
                    cb.like(cb.lower(root.get("color")), like),
                    cb.like(root.get("chassisNumber"), compact),
                    cb.like(root.get("motorNumber"), compact),
                    cb.like(root.get("registrationNumber"), compact),
                    cb.like(root.get("batteryNumber"), compact),
                    cb.like(cb.lower(customer.get("fullName")), like),
                    cb.like(customer.get("primaryMobile"), like),
                    cb.like(cb.lower(customer.get("customerCode")), like));
        };
    }
}
