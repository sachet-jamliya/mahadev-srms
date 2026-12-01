package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.entity.VehicleStatus;
import com.mahadev.srms.vehicle.service.CustomerVehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Looks up sold scooters across all customers, e.g. by chassis or registration number. */
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleSearchController {

    private final CustomerVehicleService vehicleService;

    @GetMapping
    public PageResponse<VehicleResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) VehicleStatus status,
            @PageableDefault(size = 20, sort = "purchaseDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return vehicleService.search(q, status, pageable);
    }
}
