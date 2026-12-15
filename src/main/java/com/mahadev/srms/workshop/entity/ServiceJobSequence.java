package com.mahadev.srms.workshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Last job number used in a financial year ("2026-27"); numbering restarts at 1 every April. */
@Entity
@Table(name = "service_job_sequences")
@Getter
@Setter
@NoArgsConstructor
public class ServiceJobSequence {

    @Id
    @Column(length = 7)
    private String financialYear;

    @Column(nullable = false)
    private int lastNumber;

    public ServiceJobSequence(String financialYear) {
        this.financialYear = financialYear;
    }
}
