package com.mahadev.srms.workshop.repository;

import com.mahadev.srms.workshop.entity.ServiceJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ServiceJobRepository extends JpaRepository<ServiceJob, Long>, JpaSpecificationExecutor<ServiceJob> {

    @Override
    @EntityGraph(attributePaths = {"customer", "vehicle"})
    Page<ServiceJob> findAll(Specification<ServiceJob> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "vehicle"})
    List<ServiceJob> findByVehicleIdOrderByDateInDescIdDesc(Long vehicleId);

    boolean existsByVehicleId(Long vehicleId);

    /** A mechanic's latest jobs, for the employee page. */
    @EntityGraph(attributePaths = {"customer", "vehicle"})
    List<ServiceJob> findTop10ByMechanicIdOrderByDateInDescIdDesc(Long employeeId);

    long countByMechanicIdAndStatusNot(Long employeeId, ServiceJob.Status status);

    List<ServiceJob> findByVehicleIdAndStatusIn(Long vehicleId, Collection<ServiceJob.Status> statuses);

    /** [status, count] for the workshop board's tabs. */
    @Query("select j.status, count(j) from ServiceJob j group by j.status")
    List<Object[]> countByStatus();
}
