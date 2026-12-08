package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.CustomerDocument;
import com.mahadev.srms.customer.entity.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CustomerDocumentRepository extends JpaRepository<CustomerDocument, Long> {

    List<CustomerDocument> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<CustomerDocument> findByIdAndCustomerId(Long id, Long customerId);

    /** Documents still stored under an old random name (no customer folder yet). */
    @Query("select d from CustomerDocument d join fetch d.customer where d.storedFileName not like '%/%'")
    List<CustomerDocument> findStoredWithoutFolder();

    List<CustomerDocument> findByCustomerIdAndDocumentType(Long customerId, DocumentType documentType);
}
