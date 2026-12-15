package com.mahadev.srms.mail.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.invoice.config.ShowroomProperties;
import com.mahadev.srms.invoice.dto.InvoiceCopy;
import com.mahadev.srms.invoice.entity.Invoice;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.invoice.event.InvoiceIssuedEvent;
import com.mahadev.srms.invoice.repository.InvoiceRepository;
import com.mahadev.srms.invoice.service.InvoicePdfRenderer;
import com.mahadev.srms.mail.config.SrmsMailProperties;
import com.mahadev.srms.mail.dto.MailLogResponse;
import com.mahadev.srms.mail.entity.MailLog;
import com.mahadev.srms.mail.repository.MailLogRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Emails the customer copy of a purchase bill to the customer. Runs in the background when an invoice is issued,
 * and on demand ("Send again" in the app). Every attempt is kept in mail_logs with its result.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceMailService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfRenderer pdfRenderer;
    private final MailLogRepository mailLogRepository;
    /** Present only when spring.mail.host is set. */
    private final ObjectProvider<JavaMailSender> mailSender;
    private final SrmsMailProperties mail;
    private final ShowroomProperties showroom;
    private final TransactionTemplate transaction;

    /** After an invoice is saved: send it on a mail thread, so issuing the invoice never waits for the mail server. */
    @Async("mailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInvoiceIssued(InvoiceIssuedEvent event) {
        try {
            send(event.invoiceId());
        } catch (RuntimeException e) {
            log.error("Could not email invoice {}", event.invoiceId(), e);
        }
    }

    /** Sends the customer copy now and returns the result. Cancelled invoices are not sent. */
    public MailLogResponse send(Long invoiceId) {
        InvoiceMail m = transaction.execute(status -> prepare(invoiceId));

        MailLog entry = new MailLog();
        entry.setType(MailLog.Type.INVOICE);
        entry.setInvoiceId(invoiceId);
        entry.setRecipient(m.to());
        entry.setSubject(m.subject());

        JavaMailSender sender = mailSender.getIfAvailable();
        if (!mail.enabled()) {
            return finish(entry, MailLog.Status.SKIPPED, "Mail sending is turned off (MAIL_ENABLED=false)");
        }
        if (m.to() == null) {
            return finish(entry, MailLog.Status.SKIPPED, "The customer has no email address");
        }
        if (sender == null || mail.from().isEmpty()) {
            return finish(entry, MailLog.Status.FAILED, "Mail server is not set up (MAIL_HOST and MAIL_FROM)");
        }

        entry = mailLogRepository.save(entry);          // PENDING while it is being sent
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mail.from());
            if (!showroom.email().isBlank()) {
                helper.setReplyTo(showroom.email());
            }
            helper.setTo(m.to());
            helper.setSubject(m.subject());
            helper.setText(m.html(), true);
            helper.addAttachment(m.fileName(), new ByteArrayResource(m.pdf()), "application/pdf");
            sender.send(message);
            entry.setSentAt(Instant.now());
            return finish(entry, MailLog.Status.SENT, null);
        } catch (Exception e) {
            log.warn("Emailing invoice {} to {} failed: {}", invoiceId, m.to(), e.getMessage());
            return finish(entry, MailLog.Status.FAILED, e.getMessage());
        }
    }

    public List<MailLogResponse> history(Long invoiceId) {
        return mailLogRepository.findByInvoiceIdOrderByIdDesc(invoiceId).stream().map(MailLogResponse::from).toList();
    }

    private MailLogResponse finish(MailLog entry, MailLog.Status status, String error) {
        entry.setStatus(status);
        entry.setError(error == null ? null : error.length() > 500 ? error.substring(0, 500) : error);
        return MailLogResponse.from(mailLogRepository.save(entry));
    }

    /** Reads everything the mail needs while the invoice is loaded (the PDF only when it will really be sent). */
    private InvoiceMail prepare(Long invoiceId) {
        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));
        if (inv.getStatus() != InvoiceStatus.ISSUED) {
            throw new BusinessRuleException("Invoice " + inv.getInvoiceNumber() + " is cancelled, so it is not emailed");
        }
        String to = clean(inv.getCustomerEmail());
        if (to == null) {
            to = clean(inv.getCustomer().getEmail());   // email added to the customer after the invoice was issued
        }
        String subject = "Your vehicle purchase bill " + inv.getInvoiceNumber() + " - " + showroom.name();
        String fileName = inv.getInvoiceNumber().replace('/', '-') + "-" + InvoiceCopy.CUSTOMER.fileSuffix() + ".pdf";
        byte[] pdf = mail.enabled() && to != null ? pdfRenderer.render(inv, InvoiceCopy.CUSTOMER) : null;
        return new InvoiceMail(to, subject, html(inv), fileName, pdf);
    }

    private String html(Invoice inv) {
        String phone = showroom.phone().isBlank() ? "" : "<p>For service or any help, call us on %s.</p>"
                .formatted(esc(showroom.phone()));
        return """
                <div style="font-family:Arial,sans-serif;font-size:14px;color:#1e293b">
                  <p>Dear %s,</p>
                  <p>Thank you for buying the <b>%s</b> from %s. Your vehicle purchase bill <b>%s</b>
                     dated %s is attached.</p>
                  <p>On-road price: <b>Rs. %s</b></p>
                  %s
                  <p>Regards,<br>%s<br>%s</p>
                </div>
                """.formatted(esc(inv.getCustomerName()), esc(inv.getModelName()), esc(showroom.name()),
                esc(inv.getInvoiceNumber()), inv.getInvoiceDate().format(DATE),
                InvoicePdfRenderer.number(inv.customerPrice()), phone,
                esc(showroom.name()), esc(showroom.address()));
    }

    private static String esc(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record InvoiceMail(String to, String subject, String html, String fileName, byte[] pdf) {
    }
}