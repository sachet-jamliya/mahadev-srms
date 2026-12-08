package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.CustomerActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerActivityRepository extends JpaRepository<CustomerActivity, Long> {

    Page<CustomerActivity> findByCustomerIdOrderByOccurredAtDescIdDesc(Long customerId, Pageable pageable);
}
