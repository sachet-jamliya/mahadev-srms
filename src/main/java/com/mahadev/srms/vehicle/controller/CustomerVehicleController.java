package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.vehicle.dto.VehicleRequest;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.service.CustomerVehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Scooters a customer has bought. */
@Slf4j
@RestController
@RequestMapping("/api/customers/{customerId}/vehicles")
@RequiredArgsConstructor
public class CustomerVehicleController {

    private final CustomerVehicleService vehicleService;

    @GetMapping
    public List<VehicleResponse> list(@PathVariable Long customerId) {
        log.debug("GET vehicles of customer {}", customerId);
        return vehicleService.list(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse add(@PathVariable Long customerId, @Valid @RequestBody VehicleRequest request) {
        log.debug("POST vehicle for customer {}, model {}", customerId, request.vehicleModelId());
        return vehicleService.add(customerId, request);
    }

    @GetMapping("/{vehicleId}")
    public VehicleResponse get(@PathVariable Long customerId, @PathVariable Long vehicleId,
                               Authentication authentication) {
        log.debug("GET vehicle {} of customer {}", vehicleId, customerId);
        VehicleResponse vehicle = vehicleService.get(customerId, vehicleId);
        return UserRole.MECHANIC.isRoleOf(authentication) ? vehicle.forWorkshop() : vehicle;
    }

    @PutMapping("/{vehicleId}")
    public VehicleResponse update(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                  @Valid @RequestBody VehicleRequest request) {
        log.debug("PUT vehicle {} of customer {}, model {}", vehicleId, customerId, request.vehicleModelId());
        return vehicleService.update(customerId, vehicleId, request);
    }

    @DeleteMapping("/{vehicleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        log.debug("DELETE vehicle {} of customer {}", vehicleId, customerId);
        vehicleService.delete(customerId, vehicleId);
    }
}
