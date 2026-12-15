package com.mahadev.srms.workshop.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A part fitted on a job, typed in by the service advisor. No GST on service. */
@Entity
@Table(name = "service_job_parts", indexes = @Index(name = "idx_service_job_parts_job", columnList = "job_id"))
@Getter
@Setter
@NoArgsConstructor
public class ServiceJobPart extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private ServiceJob job;

    /** Position on the job card, from 1. */
    @Column(nullable = false)
    private int lineNo;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 50)
    private String partNumber;

    @Column(nullable = false)
    private int quantity;

    /** Price of one piece. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /** Replaced under warranty: shown on the bill but not charged. */
    @Column(nullable = false)
    private boolean underWarranty;

    /** quantity × unitPrice, or 0 when under warranty. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
}
