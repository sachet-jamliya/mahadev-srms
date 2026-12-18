package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.vehicle.dto.VehicleModelRequest;
import com.mahadev.srms.vehicle.dto.VehicleModelResponse;
import com.mahadev.srms.vehicle.dto.VehicleModelStatusRequest;
import com.mahadev.srms.vehicle.service.VehicleModelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Scooter models onboarded once and picked when adding a customer's scooter. */
@Slf4j
@RestController
@RequestMapping("/api/vehicle-models")
@RequiredArgsConstructor
public class VehicleModelController {

    private final VehicleModelService modelService;

    @GetMapping
    public List<VehicleModelResponse> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        log.debug("GET vehicle models, active only {}", activeOnly);
        return modelService.list(activeOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleModelResponse create(@Valid @RequestBody VehicleModelRequest request) {
        log.debug("POST vehicle model {}", request.name());
        return modelService.create(request);
    }

    @GetMapping("/{modelId}")
    public VehicleModelResponse get(@PathVariable Long modelId) {
        log.debug("GET vehicle model {}", modelId);
        return modelService.get(modelId);
    }

    @PutMapping("/{modelId}")
    public VehicleModelResponse update(@PathVariable Long modelId, @Valid @RequestBody VehicleModelRequest request) {
        log.debug("PUT vehicle model {}", modelId);
        return modelService.update(modelId, request);
    }

    @PatchMapping("/{modelId}/status")
    public VehicleModelResponse setActive(@PathVariable Long modelId, @Valid @RequestBody VehicleModelStatusRequest request) {
        log.debug("PATCH vehicle model {} status, active {}", modelId, request.active());
        return modelService.setActive(modelId, request.active());
    }
}
