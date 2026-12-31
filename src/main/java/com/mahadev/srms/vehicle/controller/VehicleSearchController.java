package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.vehicle.dto.InsuranceCopyLink;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.entity.VehicleStatus;
import com.mahadev.srms.vehicle.service.CustomerVehicleService;
import com.mahadev.srms.vehicle.service.VehicleInsuranceCopyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Looks up sold scooters across all customers, e.g. by chassis or registration number. */
@Slf4j
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleSearchController {

    private final CustomerVehicleService vehicleService;
    private final VehicleInsuranceCopyService insuranceCopyService;

    @GetMapping
    public PageResponse<VehicleResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) VehicleStatus status,
            @PageableDefault(size = 20, sort = "purchaseDate", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication) {
        log.debug("GET vehicles search, q present {} (length {}), status {}, page {}", q != null && !q.isBlank(),
                q == null ? 0 : q.length(), status, pageable);
        PageResponse<VehicleResponse> found = vehicleService.search(q, status, pageable);
        return UserRole.MECHANIC.isRoleOf(authentication) ? found.map(VehicleResponse::forWorkshop) : found;
    }

    /** Insurance copies for a page of customers, keyed by customer id (for the customer list's download column). */
    @GetMapping("/insurance-copies")
    public Map<Long, List<InsuranceCopyLink>> insuranceCopies(@RequestParam List<Long> customerIds) {
        log.debug("GET insurance copies for {} customer(s)", customerIds.size());
        return insuranceCopyService.byCustomers(customerIds);
    }
}
