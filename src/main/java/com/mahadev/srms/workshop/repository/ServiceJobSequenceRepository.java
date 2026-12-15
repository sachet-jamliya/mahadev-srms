package com.mahadev.srms.workshop.repository;

import com.mahadev.srms.workshop.entity.ServiceJobSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ServiceJobSequenceRepository extends JpaRepository<ServiceJobSequence, String> {

    /** Locks the year's counter so two jobs opened at once never get the same number. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ServiceJobSequence s where s.financialYear = :year")
    Optional<ServiceJobSequence> lockYear(@Param("year") String year);
}
