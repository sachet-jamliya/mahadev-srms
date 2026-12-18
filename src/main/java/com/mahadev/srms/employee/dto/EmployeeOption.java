package com.mahadev.srms.employee.dto;

import com.mahadev.srms.employee.entity.Employee;

/** An active employee for the "Sold by" and "Mechanic" dropdowns. */
public record EmployeeOption(Long id, String employeeCode, String fullName, Employee.Designation designation) {
}
