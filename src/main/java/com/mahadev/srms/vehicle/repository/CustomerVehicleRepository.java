package com.mahadev.srms.vehicle.repository;

import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CustomerVehicleRepository extends JpaRepository<CustomerVehicle, Long>, JpaSpecificationExecutor<CustomerVehicle> {

    /** Loads the owner with each vehicle so search results don't query customers one by one. */
    @Override
    @EntityGraph(attributePaths = "customer")
    Page<CustomerVehicle> findAll(Specification<CustomerVehicle> spec, Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    List<CustomerVehicle> findByCustomerIdOrderByPurchaseDateDescIdDesc(Long customerId);

    @EntityGraph(attributePaths = "customer")
    Optional<CustomerVehicle> findByIdAndCustomerId(Long id, Long customerId);

    long countByVehicleModelId(Long vehicleModelId);

    /** Scooters of these customers that have an insurance copy, newest purchase first. */
    @EntityGraph(attributePaths = "customer")
    List<CustomerVehicle> findByCustomerIdInAndInsuranceCopyStoredNameIsNotNullOrderByPurchaseDateDescIdDesc(Collection<Long> customerIds);

    /** Rows of [model id, number of scooters]. */
    @Query("select v.vehicleModel.id, count(v) from CustomerVehicle v where v.vehicleModel is not null group by v.vehicleModel.id")
    List<Object[]> countByModel();

    boolean existsByChassisNumberAndIdNot(String chassisNumber, Long id);

    boolean existsByMotorNumberAndIdNot(String motorNumber, Long id);

    boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    boolean existsByBatteryNumberAndIdNot(String batteryNumber, Long id);
}
