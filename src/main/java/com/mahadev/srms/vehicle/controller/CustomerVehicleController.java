package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.vehicle.dto.VehicleRequest;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.service.CustomerVehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RestController
@RequestMapping("/api/customers/{customerId}/vehicles")
@RequiredArgsConstructor
public class CustomerVehicleController {

    private final CustomerVehicleService vehicleService;

    @GetMapping
    public List<VehicleResponse> list(@PathVariable Long customerId) {
        return vehicleService.list(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse add(@PathVariable Long customerId, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.add(customerId, request);
    }

    @GetMapping("/{vehicleId}")
    public VehicleResponse get(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        return vehicleService.get(customerId, vehicleId);
    }

    @PutMapping("/{vehicleId}")
    public VehicleResponse update(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                  @Valid @RequestBody VehicleRequest request) {
        return vehicleService.update(customerId, vehicleId, request);
    }

    @DeleteMapping("/{vehicleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        vehicleService.delete(customerId, vehicleId);
    }
}
