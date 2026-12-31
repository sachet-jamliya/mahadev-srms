package com.mahadev.srms.auth.repository;

import com.mahadev.srms.auth.entity.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsernameIgnoreCase(String username);

    Optional<AppUser> findByEmployeeId(Long employeeId);

    @EntityGraph(attributePaths = "employee")
    List<AppUser> findAllByOrderByFullNameAscIdAsc();
}
