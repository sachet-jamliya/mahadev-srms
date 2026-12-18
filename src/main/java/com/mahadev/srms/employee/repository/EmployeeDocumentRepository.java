package com.mahadev.srms.employee.repository;

import com.mahadev.srms.employee.entity.EmployeeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {

    List<EmployeeDocument> findByEmployeeIdOrderByDocumentTypeAsc(Long employeeId);

    List<EmployeeDocument> findByEmployeeIdAndDocumentType(Long employeeId, EmployeeDocument.Type type);

    List<EmployeeDocument> findByEmployeeIdInAndDocumentType(List<Long> employeeIds, EmployeeDocument.Type type);

    Optional<EmployeeDocument> findByIdAndEmployeeId(Long id, Long employeeId);
}
