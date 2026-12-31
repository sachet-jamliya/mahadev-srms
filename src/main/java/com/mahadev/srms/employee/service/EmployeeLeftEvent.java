package com.mahadev.srms.employee.service;

/** Published when an employee is marked as left, so that their login is switched off in the same transaction. */
public record EmployeeLeftEvent(Long employeeId) {
}
