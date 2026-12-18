package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.dto.ActivityResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerActivity;
import com.mahadev.srms.customer.repository.CustomerActivityRepository;
import com.mahadev.srms.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Writes and reads the customer activity timeline. Other modules call {@link #record} inside their
 * own transaction, so a timeline entry is saved only if the change it describes is saved.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerActivityService {

    private final CustomerActivityRepository activityRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public void record(Customer customer, ActivityType type, String description, String referenceType, Long referenceId) {
        CustomerActivity activity = new CustomerActivity();
        activity.setCustomer(customer);
        activity.setActivityType(type);
        activity.setDescription(description);
        activity.setOccurredAt(Instant.now());
        activity.setReferenceType(referenceType);
        activity.setReferenceId(referenceId);
        activityRepository.save(activity);
        log.debug("Activity {} recorded for customer {} ({} {})", type, customer.getId(), referenceType, referenceId);
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> timeline(Long customerId, Pageable pageable) {
        log.debug("Loading timeline of customer {} (page {})", customerId, pageable);
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer", customerId);
        }
        return PageResponse.of(
                activityRepository.findByCustomerIdOrderByOccurredAtDescIdDesc(customerId, pageable),
                CustomerMapper::toResponse);
    }
}
