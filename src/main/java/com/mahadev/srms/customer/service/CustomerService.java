package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.dto.CustomerCreateRequest;
import com.mahadev.srms.customer.dto.CustomerResponse;
import com.mahadev.srms.customer.dto.CustomerStatusRequest;
import com.mahadev.srms.customer.dto.CustomerUpdateRequest;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerAddress;
import com.mahadev.srms.customer.entity.CustomerStatus;
import com.mahadev.srms.customer.entity.CustomerType;
import com.mahadev.srms.customer.entity.RelationType;
import com.mahadev.srms.customer.repository.CustomerAddressRepository;
import com.mahadev.srms.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CustomerAddressService addressService;
    private final CustomerActivityService activityService;

    @Transactional
    public CustomerResponse create(CustomerCreateRequest request) {
        String mobile = request.primaryMobile().trim();
        if (customerRepository.existsByPrimaryMobile(mobile)) {
            throw new DuplicateResourceException("A customer with mobile " + mobile + " already exists");
        }

        Customer customer = new Customer();
        customer.setFullName(request.fullName().trim());
        customer.setPrimaryMobile(mobile);
        customer.setAlternateMobile(CustomerMapper.clean(request.alternateMobile()));
        setRelative(customer, request.relationType(), request.relativeName());
        customer.setEmail(normalizeEmail(request.email()));
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setCustomerType(request.customerType() == null ? CustomerType.INDIVIDUAL : request.customerType());
        customer.setBusinessName(CustomerMapper.clean(request.businessName()));
        customer.setGstin(CustomerMapper.clean(request.gstin()));
        customer.setCustomerSince(request.customerSince() == null ? LocalDate.now() : request.customerSince());
        customer.setStatus(CustomerStatus.ACTIVE);
        validateBusinessFields(customer);

        customer = customerRepository.saveAndFlush(customer);
        customer.setCustomerCode("CUST-%04d".formatted(customer.getId()));

        activityService.record(customer, ActivityType.CUSTOMER_REGISTERED,
                "Customer registered: " + customer.getFullName(), "CUSTOMER", customer.getId());

        CustomerAddress primaryAddress = null;
        if (request.address() != null) {
            primaryAddress = addressService.addAddress(customer, request.address(), true);
        }
        log.info("Customer {} ({}) created", customer.getId(), customer.getCustomerCode());
        return CustomerMapper.toResponse(customer, primaryAddress);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        log.debug("Loading customer {}", id);
        Customer customer = getEntity(id);
        return CustomerMapper.toResponse(customer,
                addressRepository.findFirstByCustomerIdAndPrimaryAddressTrue(id).orElse(null));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getByMobile(String mobile) {
        log.debug("Looking up customer by mobile");
        Customer customer = customerRepository.findByPrimaryMobile(mobile.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Customer with mobile", mobile));
        return CustomerMapper.toResponse(customer,
                addressRepository.findFirstByCustomerIdAndPrimaryAddressTrue(customer.getId()).orElse(null));
    }

    /**
     * Searches by name, customer code, mobile (primary or alternate) or email, optionally filtered
     * by status and type.
     */
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> search(String query, CustomerStatus status, CustomerType type, Pageable pageable) {
        log.debug("Customer search: text present={} (length {}), status={}, type={}, page={}",
                query != null && !query.isBlank(), query == null ? 0 : query.length(), status, type, pageable);
        List<Specification<Customer>> filters = new ArrayList<>();
        Specification<Customer> text = matchesText(query);
        if (text != null) {
            filters.add(text);
        }
        if (status != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (type != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("customerType"), type));
        }
        Specification<Customer> spec = Specification.allOf(filters);

        Page<Customer> page = customerRepository.findAll(spec, pageable);
        log.debug("Customer search returned {} of {} (page {})",
                page.getNumberOfElements(), page.getTotalElements(), page.getNumber());
        List<Long> ids = page.getContent().stream().map(Customer::getId).toList();
        Map<Long, CustomerAddress> primaryAddresses = ids.isEmpty() ? Map.of()
                : addressRepository.findByCustomerIdInAndPrimaryAddressTrue(ids).stream()
                .collect(Collectors.toMap(a -> a.getCustomer().getId(), Function.identity(), (a, b) -> a));
        return PageResponse.of(page, c -> CustomerMapper.toResponse(c, primaryAddresses.get(c.getId())));
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerUpdateRequest request) {
        Customer customer = getEntity(id);
        String mobile = request.primaryMobile().trim();
        if (customerRepository.existsByPrimaryMobileAndIdNot(mobile, id)) {
            throw new DuplicateResourceException("A customer with mobile " + mobile + " already exists");
        }

        customer.setFullName(request.fullName().trim());
        customer.setPrimaryMobile(mobile);
        customer.setAlternateMobile(CustomerMapper.clean(request.alternateMobile()));
        setRelative(customer, request.relationType(), request.relativeName());
        customer.setEmail(normalizeEmail(request.email()));
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setCustomerType(request.customerType());
        customer.setBusinessName(CustomerMapper.clean(request.businessName()));
        customer.setGstin(CustomerMapper.clean(request.gstin()));
        customer.setCustomerSince(request.customerSince());
        validateBusinessFields(customer);

        activityService.record(customer, ActivityType.PROFILE_UPDATED, "Customer profile updated", "CUSTOMER", id);
        log.info("Customer {} ({}) updated", id, customer.getCustomerCode());
        return get(id);
    }

    @Transactional
    public CustomerResponse changeStatus(Long id, CustomerStatusRequest request) {
        Customer customer = getEntity(id);
        CustomerStatus previous = customer.getStatus();
        if (previous != request.status()) {
            customer.setStatus(request.status());
            String reason = CustomerMapper.clean(request.reason());
            activityService.record(customer, ActivityType.STATUS_CHANGED,
                    "Status changed to " + request.status() + (reason == null ? "" : " (" + reason + ")"),
                    "CUSTOMER", id);
            log.info("Customer {} ({}) status changed from {} to {}", id, customer.getCustomerCode(),
                    previous, request.status());
        } else {
            log.debug("Customer {} already {}, status change skipped", id, previous);
        }
        return get(id);
    }

    /** Loads a customer or throws 404. Used by the other customer-related modules. */
    @Transactional(readOnly = true)
    public Customer getEntity(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    /** The relation is kept only together with a name; a name without a relation is rejected. */
    private static void setRelative(Customer customer, RelationType type, String name) {
        String cleaned = CustomerMapper.clean(name);
        if (cleaned != null && type == null) {
            throw new BusinessRuleException("relationType (FATHER or HUSBAND) is required when relativeName is given");
        }
        customer.setRelativeName(cleaned);
        customer.setRelationType(cleaned == null ? null : type);
    }

    private static void validateBusinessFields(Customer customer) {
        if (customer.getCustomerType() == CustomerType.BUSINESS && customer.getBusinessName() == null) {
            throw new BusinessRuleException("businessName is required for business customers");
        }
    }

    private static String normalizeEmail(String email) {
        String cleaned = CustomerMapper.clean(email);
        return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
    }

    private static Specification<Customer> matchesText(String query) {
        String cleaned = CustomerMapper.clean(query);
        if (cleaned == null) {
            return null;
        }
        String pattern = "%" + cleaned.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, q, cb) -> cb.or(
                cb.like(cb.lower(root.get("fullName")), pattern, '\\'),
                cb.like(cb.lower(root.get("customerCode")), pattern, '\\'),
                cb.like(root.get("primaryMobile"), pattern, '\\'),
                cb.like(root.get("alternateMobile"), pattern, '\\'),
                cb.like(cb.lower(root.get("email")), pattern, '\\'),
                cb.like(cb.lower(root.get("businessName")), pattern, '\\'));
    }
}
