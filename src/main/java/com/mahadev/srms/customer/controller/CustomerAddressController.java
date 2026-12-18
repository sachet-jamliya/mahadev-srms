package com.mahadev.srms.customer.controller;

import com.mahadev.srms.customer.dto.AddressRequest;
import com.mahadev.srms.customer.dto.AddressResponse;
import com.mahadev.srms.customer.service.CustomerAddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@RestController
@RequestMapping("/api/customers/{customerId}/addresses")
@RequiredArgsConstructor
public class CustomerAddressController {

    private final CustomerAddressService addressService;

    @GetMapping
    public List<AddressResponse> list(@PathVariable Long customerId) {
        log.debug("GET addresses of customer {}", customerId);
        return addressService.list(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse add(@PathVariable Long customerId, @Valid @RequestBody AddressRequest request) {
        log.debug("POST address for customer {}", customerId);
        return addressService.add(customerId, request);
    }

    @PutMapping("/{addressId}")
    public AddressResponse update(@PathVariable Long customerId, @PathVariable Long addressId,
                                  @Valid @RequestBody AddressRequest request) {
        log.debug("PUT address {} of customer {}", addressId, customerId);
        return addressService.update(customerId, addressId, request);
    }

    @DeleteMapping("/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long addressId) {
        log.debug("DELETE address {} of customer {}", addressId, customerId);
        addressService.delete(customerId, addressId);
    }
}
