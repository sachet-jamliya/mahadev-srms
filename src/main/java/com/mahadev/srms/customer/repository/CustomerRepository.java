package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

    boolean existsByPrimaryMobile(String primaryMobile);

    boolean existsByPrimaryMobileAndIdNot(String primaryMobile, Long id);

    Optional<Customer> findByPrimaryMobile(String primaryMobile);
}
