package com.mahadev.srms.customer.repository;

import com.mahadev.srms.customer.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    List<CustomerAddress> findByCustomerIdOrderByPrimaryAddressDescIdAsc(Long customerId);

    Optional<CustomerAddress> findByIdAndCustomerId(Long id, Long customerId);

    Optional<CustomerAddress> findFirstByCustomerIdAndPrimaryAddressTrue(Long customerId);

    List<CustomerAddress> findByCustomerIdInAndPrimaryAddressTrue(Collection<Long> customerIds);

    long countByCustomerId(Long customerId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CustomerAddress a set a.primaryAddress = false where a.customer.id = :customerId")
    void clearPrimary(@Param("customerId") Long customerId);
}
