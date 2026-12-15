package com.mahadev.srms.mail.controller;

import com.mahadev.srms.mail.dto.MailLogResponse;
import com.mahadev.srms.mail.service.InvoiceMailService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class InvoiceMailController {

    private final InvoiceMailService invoiceMailService;

    /** Every time this invoice was emailed (newest first) and the result. */
    @GetMapping("/api/invoices/{invoiceId}/mails")
    public List<MailLogResponse> history(@PathVariable Long invoiceId) {
        return invoiceMailService.history(invoiceId);
    }

    /** Emails the customer copy now (e.g. after a failure, or after adding the customer's email). */
    @PostMapping("/api/invoices/{invoiceId}/mails")
    public MailLogResponse send(@PathVariable Long invoiceId) {
        return invoiceMailService.send(invoiceId);
    }
}