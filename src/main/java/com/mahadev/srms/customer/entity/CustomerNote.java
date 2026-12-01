package com.mahadev.srms.customer.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Internal staff note about a customer. */
@Entity
@Table(name = "customer_notes")
@Getter
@Setter
@NoArgsConstructor
public class CustomerNote extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(length = 100)
    private String createdBy;
}
