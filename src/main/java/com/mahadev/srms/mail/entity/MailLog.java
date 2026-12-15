package com.mahadev.srms.mail.entity;

import com.mahadev.srms.common.entity.BaseEntity;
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

import java.time.Instant;

/** One attempt to email a customer, whether it was sent, failed or skipped. */
@Entity
@Table(name = "mail_logs", indexes = @Index(name = "idx_mail_logs_invoice", columnList = "invoiceId"))
@Getter
@Setter
@NoArgsConstructor
public class MailLog extends BaseEntity {

    /** What the mail is about. */
    public enum Type {
        /** Customer copy of the purchase bill, sent when the invoice is issued. */
        INVOICE
    }

    /** What happened to the mail. */
    public enum Status {
        /** Being sent right now. */
        PENDING,
        SENT,
        /** The mail server refused it or could not be reached; see the error. Can be sent again. */
        FAILED,
        /** Not sent on purpose: mail is turned off, or the customer has no email address. */
        SKIPPED
    }

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Type type;

    /** The invoice the mail is about (for INVOICE mails). */
    private Long invoiceId;

    @Column(length = 150)
    private String recipient;

    @Column(nullable = false, length = 200)
    private String subject;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Status status = Status.PENDING;

    /** Why it failed or was skipped. */
    @Column(length = 500)
    private String error;

    private Instant sentAt;
}