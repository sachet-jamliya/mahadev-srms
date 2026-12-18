package com.mahadev.srms.employee.dto;

import com.mahadev.srms.customer.entity.RelationType;
import com.mahadev.srms.employee.entity.Employee;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String employeeCode,
        String fullName,
        RelationType relationType,
        String relativeName,
        Employee.Gender gender,
        LocalDate dateOfBirth,
        String primaryMobile,
        String alternateMobile,
        String email,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String pinCode,
        String emergencyContactName,
        String emergencyContactMobile,
        Employee.Designation designation,
        LocalDate joiningDate,
        BigDecimal monthlySalary,
        Employee.Status status,
        LocalDate leavingDate,
        String leavingReason,
        String remarks,
        /** PDF, e.g. /api/employees/3/joining-letter; add ?inline=true to view it in the browser. */
        String joiningLetterUrl,
        /** PDF; only once the employee is marked as left, otherwise null. */
        String relievingLetterUrl,
        /** The employee's photo, if uploaded. */
        String photoUrl,
        Instant createdAt
) {
}
