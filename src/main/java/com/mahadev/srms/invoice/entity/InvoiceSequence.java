package com.mahadev.srms.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Last invoice number used in a financial year ("2026-27"); numbering restarts at 1 every April. */
@Entity
@Table(name = "invoice_sequences")
@Getter
@Setter
@NoArgsConstructor
public class InvoiceSequence {

    @Id
    @Column(length = 7)
    private String financialYear;

    @Column(nullable = false)
    private int lastNumber;

    public InvoiceSequence(String financialYear) {
        this.financialYear = financialYear;
    }
}
