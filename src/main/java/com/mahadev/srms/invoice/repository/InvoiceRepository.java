package com.mahadev.srms.invoice.repository;

import com.mahadev.srms.invoice.entity.Invoice;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {

    @Override
    Page<Invoice> findAll(Specification<Invoice> spec, Pageable pageable);

    boolean existsByVehicleIdAndStatus(Long vehicleId, InvoiceStatus status);

    List<Invoice> findByVehicleIdOrderByIdDesc(Long vehicleId);

    List<Invoice> findByCustomerIdOrderByInvoiceDateDescIdDesc(Long customerId);

    /** An employee's latest sales, for the employee page. */
    @EntityGraph(attributePaths = "customer")
    List<Invoice> findTop10BySoldByIdOrderByInvoiceDateDescIdDesc(Long employeeId);

    long countBySoldByIdAndStatus(Long employeeId, InvoiceStatus status);

    List<Invoice> findByCustomerIdInAndStatusOrderByInvoiceDateDescIdDesc(Collection<Long> customerIds, InvoiceStatus status);
}
