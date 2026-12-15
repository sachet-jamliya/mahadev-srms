package com.mahadev.srms.invoice.controller;

import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.invoice.dto.InvoiceCancelRequest;
import com.mahadev.srms.invoice.dto.InvoiceCopy;
import com.mahadev.srms.invoice.dto.InvoiceLink;
import com.mahadev.srms.invoice.dto.InvoiceRequest;
import com.mahadev.srms.invoice.dto.InvoiceResponse;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    /** Issues the invoice for one of the customer's scooters. */
    @PostMapping("/api/customers/{customerId}/vehicles/{vehicleId}/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse issue(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                 @Valid @RequestBody InvoiceRequest request) {
        log.debug("POST invoice for vehicle {} of customer {}, date {}", vehicleId, customerId, request.invoiceDate());
        return invoiceService.issue(customerId, vehicleId, request);
    }

    /** All invoices of a scooter (newest first), including cancelled ones. */
    @GetMapping("/api/customers/{customerId}/vehicles/{vehicleId}/invoices")
    public List<InvoiceResponse> forVehicle(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        log.debug("GET invoices of vehicle {} (customer {})", vehicleId, customerId);
        return invoiceService.forVehicle(customerId, vehicleId);
    }

    @GetMapping("/api/customers/{customerId}/invoices")
    public List<InvoiceResponse> forCustomer(@PathVariable Long customerId) {
        log.debug("GET invoices of customer {}", customerId);
        return invoiceService.forCustomer(customerId);
    }

    @GetMapping("/api/invoices")
    public PageResponse<InvoiceResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = {"invoiceDate", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        log.debug("GET invoices search, q present {} (length {}), status {}, customer {}, from {} to {}, page {}",
                q != null && !q.isBlank(), q == null ? 0 : q.length(), status, customerId, from, to, pageable);
        return invoiceService.search(q, status, customerId, from, to, pageable);
    }

    /** Issued invoices for a page of customers, keyed by customer id (for the customer list's download column). */
    @GetMapping("/api/invoices/by-customers")
    public Map<Long, List<InvoiceLink>> byCustomers(@RequestParam List<Long> customerIds) {
        log.debug("GET issued invoices for {} customer(s)", customerIds.size());
        return invoiceService.issuedByCustomers(customerIds);
    }

    @GetMapping("/api/invoices/{invoiceId}")
    public InvoiceResponse get(@PathVariable Long invoiceId) {
        log.debug("GET invoice {}", invoiceId);
        return invoiceService.get(invoiceId);
    }

    /**
     * One printed copy of the invoice as a PDF: {@code copy=RTO} (ex-showroom price) or {@code CUSTOMER} (on-road
     * price, the default). {@code inline=true} opens it in the browser instead of downloading.
     */
    @GetMapping("/api/invoices/{invoiceId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long invoiceId,
                                      @RequestParam(defaultValue = "CUSTOMER") InvoiceCopy copy,
                                      @RequestParam(defaultValue = "false") boolean inline) {
        log.debug("GET invoice {} PDF, copy {}, inline {}", invoiceId, copy, inline);
        byte[] pdf = invoiceService.pdf(invoiceId, copy);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(invoiceService.fileName(invoiceId, copy)).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdf);
    }

    @PostMapping("/api/invoices/{invoiceId}/cancel")
    public InvoiceResponse cancel(@PathVariable Long invoiceId, @Valid @RequestBody InvoiceCancelRequest request) {
        log.debug("POST cancel invoice {}", invoiceId);
        return invoiceService.cancel(invoiceId, request.reason());
    }
}
