package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.customer.dto.AddressRequest;
import com.mahadev.srms.customer.dto.AddressResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.AddressType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerAddress;
import com.mahadev.srms.customer.repository.CustomerAddressRepository;
import com.mahadev.srms.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** A customer can have several addresses; exactly one of them is primary once any exist. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAddressService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CustomerActivityService activityService;

    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long customerId) {
        log.debug("Listing addresses of customer {}", customerId);
        loadCustomer(customerId);
        return addressRepository.findByCustomerIdOrderByPrimaryAddressDescIdAsc(customerId).stream()
                .map(CustomerMapper::toResponse).toList();
    }

    @Transactional
    public AddressResponse add(Long customerId, AddressRequest request) {
        Customer customer = loadCustomer(customerId);
        return CustomerMapper.toResponse(addAddress(customer, request, Boolean.TRUE.equals(request.primary())));
    }

    @Transactional
    public AddressResponse update(Long customerId, Long addressId, AddressRequest request) {
        CustomerAddress address = loadAddress(customerId, addressId);
        boolean makePrimary = Boolean.TRUE.equals(request.primary()) && !address.isPrimaryAddress();
        if (makePrimary) {
            addressRepository.clearPrimary(customerId);
            address = loadAddress(customerId, addressId);
            address.setPrimaryAddress(true);
        }
        apply(address, request);
        activityService.record(address.getCustomer(), ActivityType.ADDRESS_UPDATED,
                "Address updated: " + address.getCity(), "ADDRESS", addressId);
        log.info("Address {} of customer {} updated (made primary: {})", addressId, customerId, makePrimary);
        return CustomerMapper.toResponse(address);
    }

    @Transactional
    public void delete(Long customerId, Long addressId) {
        CustomerAddress address = loadAddress(customerId, addressId);
        Customer customer = address.getCustomer();
        boolean wasPrimary = address.isPrimaryAddress();
        addressRepository.delete(address);
        addressRepository.flush();
        if (wasPrimary) {
            addressRepository.findByCustomerIdOrderByPrimaryAddressDescIdAsc(customerId).stream()
                    .findFirst()
                    .ifPresent(next -> {
                        next.setPrimaryAddress(true);
                        log.debug("Address {} of customer {} is now primary", next.getId(), customerId);
                    });
        }
        activityService.record(customer, ActivityType.ADDRESS_REMOVED,
                "Address removed: " + address.getCity(), "ADDRESS", addressId);
        log.info("Address {} of customer {} deleted (was primary: {})", addressId, customerId, wasPrimary);
    }

    /** Adds an address; the first address a customer gets is always primary. */
    @Transactional
    CustomerAddress addAddress(Customer customer, AddressRequest request, boolean primary) {
        boolean first = addressRepository.countByCustomerId(customer.getId()) == 0;
        if (primary && !first) {
            addressRepository.clearPrimary(customer.getId());
        }
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setPrimaryAddress(primary || first);
        apply(address, request);
        address = addressRepository.save(address);
        activityService.record(customer, ActivityType.ADDRESS_ADDED,
                "Address added: " + address.getCity(), "ADDRESS", address.getId());
        log.info("Address {} added to customer {} ({}), primary: {}", address.getId(), customer.getId(),
                customer.getCustomerCode(), address.isPrimaryAddress());
        return address;
    }

    private static void apply(CustomerAddress address, AddressRequest request) {
        address.setAddressType(request.addressType() == null ? AddressType.HOME : request.addressType());
        address.setLine1(request.line1().trim());
        address.setLine2(CustomerMapper.clean(request.line2()));
        address.setLandmark(CustomerMapper.clean(request.landmark()));
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPinCode(request.pinCode().trim());
    }

    private Customer loadCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
    }

    private CustomerAddress loadAddress(Long customerId, Long addressId) {
        return addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
    }
}
