package com.mahadev.srms.mail.dto;

import com.mahadev.srms.mail.entity.MailLog;

import java.time.Instant;

public record MailLogResponse(Long id, MailLog.Type type, Long invoiceId, String recipient, String subject,
                              MailLog.Status status, String error, Instant sentAt, Instant createdAt) {

    public static MailLogResponse from(MailLog m) {
        return new MailLogResponse(m.getId(), m.getType(), m.getInvoiceId(), m.getRecipient(), m.getSubject(),
                m.getStatus(), m.getError(), m.getSentAt(), m.getCreatedAt());
    }
}