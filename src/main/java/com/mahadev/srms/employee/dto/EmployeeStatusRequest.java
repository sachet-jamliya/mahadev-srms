package com.mahadev.srms.employee.dto;

import com.mahadev.srms.employee.entity.Employee;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Marks an employee as LEFT (with the last working day) or back to ACTIVE when they rejoin. */
public record EmployeeStatusRequest(
        @NotNull Employee.Status status,
        /** Last working day; required for LEFT. */
        LocalDate leavingDate,
        @Size(max = 300) String reason
) {
}
