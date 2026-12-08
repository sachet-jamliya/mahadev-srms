package com.mahadev.srms.invoice.repository;

import com.mahadev.srms.invoice.entity.InvoiceSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvoiceSequenceRepository extends JpaRepository<InvoiceSequence, String> {

    /** Locks the year's counter so two invoices issued at once never get the same number. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from InvoiceSequence s where s.financialYear = :year")
    Optional<InvoiceSequence> lockYear(@Param("year") String year);
}
