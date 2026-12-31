package com.mahadev.srms.customer.controller;

import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.dto.ActivityResponse;
import com.mahadev.srms.customer.dto.CustomerCreateRequest;
import com.mahadev.srms.customer.dto.CustomerResponse;
import com.mahadev.srms.customer.dto.CustomerStatusRequest;
import com.mahadev.srms.customer.dto.CustomerUpdateRequest;
import com.mahadev.srms.customer.entity.CustomerStatus;
import com.mahadev.srms.customer.entity.CustomerType;
import com.mahadev.srms.customer.service.CustomerActivityService;
import com.mahadev.srms.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Slf4j
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerActivityService activityService;

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerCreateRequest request) {
        log.debug("POST customer");
        CustomerResponse created = customerService.create(request);
        return ResponseEntity.created(URI.create("/api/customers/" + created.id())).body(created);
    }

    /** Lists customers. {@code q} matches name, customer code, mobile, email or business name. */
    @GetMapping
    public PageResponse<CustomerResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(required = false) CustomerType type,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        log.debug("GET customers (status {}, type {}, page {})", status, type, pageable);
        return customerService.search(q, status, type, pageable);
    }

    /** Exact lookup by primary mobile, e.g. when a customer walks into the showroom. */
    @GetMapping("/lookup")
    public CustomerResponse lookupByMobile(@RequestParam String mobile, Authentication authentication) {
        log.debug("GET customer lookup by mobile");
        CustomerResponse customer = customerService.getByMobile(mobile);
        return UserRole.MECHANIC.isRoleOf(authentication) ? customer.forWorkshop() : customer;
    }

    @GetMapping("/{customerId}")
    public CustomerResponse get(@PathVariable Long customerId) {
        log.debug("GET customer {}", customerId);
        return customerService.get(customerId);
    }

    @PutMapping("/{customerId}")
    public CustomerResponse update(@PathVariable Long customerId, @Valid @RequestBody CustomerUpdateRequest request) {
        log.debug("PUT customer {}", customerId);
        return customerService.update(customerId, request);
    }

    /** Activates or deactivates a customer. Customers are never hard-deleted, to keep their history intact. */
    @PatchMapping("/{customerId}/status")
    public CustomerResponse changeStatus(@PathVariable Long customerId, @Valid @RequestBody CustomerStatusRequest request) {
        log.debug("PATCH customer {} status to {}", customerId, request.status());
        return customerService.changeStatus(customerId, request);
    }

    @GetMapping("/{customerId}/timeline")
    public PageResponse<ActivityResponse> timeline(@PathVariable Long customerId,
                                                   @PageableDefault(size = 50) Pageable pageable) {
        log.debug("GET customer {} timeline (page {})", customerId, pageable);
        return activityService.timeline(customerId, pageable);
    }
}
