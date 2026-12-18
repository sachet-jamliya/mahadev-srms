package com.mahadev.srms.employee.dto;

import com.mahadev.srms.customer.entity.RelationType;
import com.mahadev.srms.employee.entity.Employee;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Adds or edits an employee (the same fields for both). Leaving is recorded with the status endpoint. */
public record EmployeeRequest(
        @NotBlank @Size(max = 150) String fullName,
        RelationType relationType,
        @Size(max = 150) String relativeName,
        Employee.Gender gender,
        @Past LocalDate dateOfBirth,
        @NotBlank @Pattern(regexp = MOBILE, message = MOBILE_MESSAGE) String primaryMobile,
        @Pattern(regexp = MOBILE, message = MOBILE_MESSAGE) String alternateMobile,
        @Email @Size(max = 150) String email,
        @Size(max = 255) String addressLine1,
        @Size(max = 255) String addressLine2,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Pattern(regexp = "^[1-9][0-9]{5}$", message = "must be a valid 6-digit PIN code") String pinCode,
        @Size(max = 150) String emergencyContactName,
        @Pattern(regexp = MOBILE, message = MOBILE_MESSAGE) String emergencyContactMobile,
        @NotNull Employee.Designation designation,
        @NotNull LocalDate joiningDate,
        @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal monthlySalary,
        @Size(max = 500) String remarks
) {
    /** Indian 10-digit mobile number. */
    static final String MOBILE = "^[6-9][0-9]{9}$";
    static final String MOBILE_MESSAGE = "must be a 10-digit Indian mobile number";
}
