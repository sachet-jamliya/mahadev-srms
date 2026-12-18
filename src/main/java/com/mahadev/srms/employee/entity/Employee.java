package com.mahadev.srms.employee.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import com.mahadev.srms.customer.entity.RelationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A person working at the showroom. Employees are never deleted: someone who leaves is marked {@link Status#LEFT}
 * with a leaving date, so their invoices, service jobs and relieving letter stay available.
 */
@Entity
@Table(name = "employees", indexes = {
        @Index(name = "idx_employees_full_name", columnList = "full_name"),
        @Index(name = "idx_employees_status", columnList = "status")})
@Getter
@Setter
@NoArgsConstructor
public class Employee extends BaseEntity {

    public enum Designation {
        OWNER, MANAGER, SALES_EXECUTIVE, MECHANIC, ACCOUNTANT, HELPER;

        /** "Sales Executive", as printed on letters. */
        public String label() {
            return switch (this) {
                case OWNER -> "Owner";
                case MANAGER -> "Manager";
                case SALES_EXECUTIVE -> "Sales Executive";
                case MECHANIC -> "Mechanic";
                case ACCOUNTANT -> "Accountant";
                case HELPER -> "Helper";
            };
        }
    }

    public enum Status {
        ACTIVE, LEFT
    }

    public enum Gender {
        MALE, FEMALE, OTHER
    }

    /** Human-friendly code such as EMP-0001, assigned after the first save. */
    @Column(unique = true, length = 20)
    private String employeeCode;

    @Column(nullable = false, length = 150)
    private String fullName;

    /** Father's or husband's name, as on ID cards and printed on the letters (S/O, D/O, W/O). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private RelationType relationType;

    @Column(length = 150)
    private String relativeName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private Gender gender;

    private LocalDate dateOfBirth;

    @Column(nullable = false, unique = true, length = 15)
    private String primaryMobile;

    @Column(length = 15)
    private String alternateMobile;

    @Column(length = 150)
    private String email;

    @Column(length = 255)
    private String addressLine1;

    @Column(length = 255)
    private String addressLine2;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 10)
    private String pinCode;

    @Column(length = 150)
    private String emergencyContactName;

    @Column(length = 15)
    private String emergencyContactMobile;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Designation designation;

    @Column(nullable = false)
    private LocalDate joiningDate;

    /** Monthly salary in rupees, printed on the joining letter; optional. */
    @Column(precision = 10, scale = 2)
    private BigDecimal monthlySalary;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Status status = Status.ACTIVE;

    /** Last working day; set when the employee is marked as left. */
    private LocalDate leavingDate;

    @Column(length = 300)
    private String leavingReason;

    @Column(length = 500)
    private String remarks;

    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
