package com.mahadev.srms.customer.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Main customer record. Addresses, documents, notes and activity are kept in their own tables. */
@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customers_full_name", columnList = "full_name"),
        @Index(name = "idx_customers_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class Customer extends BaseEntity {

    /** Human-friendly code such as CUST-0001, assigned after the first save. */
    @Column(unique = true, length = 20)
    private String customerCode;

    @Column(nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 15)
    private String primaryMobile;

    @Column(length = 15)
    private String alternateMobile;

    /** Father's or husband's name, as printed on Indian ID and RTO forms (S/O, D/O, W/O). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private RelationType relationType;

    @Column(length = 150)
    private String relativeName;

    @Column(length = 150)
    private String email;

    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CustomerType customerType = CustomerType.INDIVIDUAL;

    /** Business name, used when the customer type is BUSINESS. */
    @Column(length = 200)
    private String businessName;

    @Column(length = 15)
    private String gstin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Column(nullable = false)
    private LocalDate customerSince;
}
