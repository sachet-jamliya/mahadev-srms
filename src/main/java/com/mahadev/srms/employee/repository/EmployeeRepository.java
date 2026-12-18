package com.mahadev.srms.employee.repository;

import com.mahadev.srms.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    boolean existsByPrimaryMobile(String primaryMobile);

    boolean existsByPrimaryMobileAndIdNot(String primaryMobile, Long id);

    List<Employee> findByStatusOrderByFullNameAsc(Employee.Status status);
}
