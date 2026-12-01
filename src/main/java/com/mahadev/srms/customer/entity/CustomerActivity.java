package com.mahadev.srms.customer.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One entry in the customer activity timeline, written automatically by the services. */
@Entity
@Table(name = "customer_activities", indexes = {
        @Index(name = "idx_customer_activities_customer_time", columnList = "customer_id, occurred_at")
})
@Getter
@Setter
@NoArgsConstructor
public class CustomerActivity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 40)
    private ActivityType activityType;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false)
    private Instant occurredAt;

    /** What the entry points at, e.g. "NOTE" with the note id. */
    @Column(length = 40)
    private String referenceType;

    private Long referenceId;
}
