package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.CustomerDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerDocumentRepository extends JpaRepository<CustomerDocument, Long> {

    List<CustomerDocument> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<CustomerDocument> findByIdAndCustomerId(Long id, Long customerId);
}
