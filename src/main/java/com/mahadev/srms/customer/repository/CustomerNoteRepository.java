package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.CustomerNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerNoteRepository extends JpaRepository<CustomerNote, Long> {

    List<CustomerNote> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    Optional<CustomerNote> findByIdAndCustomerId(Long id, Long customerId);
}
