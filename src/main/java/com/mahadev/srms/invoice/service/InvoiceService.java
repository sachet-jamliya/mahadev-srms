package com.mahadev.srms.invoice.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerAddress;
import com.mahadev.srms.customer.entity.RelationType;
import com.mahadev.srms.customer.repository.CustomerAddressRepository;
import com.mahadev.srms.customer.service.CustomerActivityService;
import com.mahadev.srms.customer.service.CustomerService;
import com.mahadev.srms.invoice.dto.InvoiceCopy;
import com.mahadev.srms.invoice.dto.InvoiceLink;
import com.mahadev.srms.invoice.dto.InvoiceRequest;
import com.mahadev.srms.invoice.dto.InvoiceResponse;
import com.mahadev.srms.invoice.entity.Invoice;
import com.mahadev.srms.invoice.entity.InvoiceSequence;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.invoice.repository.InvoiceRepository;
import com.mahadev.srms.invoice.repository.InvoiceSequenceRepository;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.employee.service.EmployeeService;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.mahadev.srms.invoice.service.InvoiceMath.money;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceService {

    /** GST on electric vehicles; the ex-showroom price includes it. */
    static final BigDecimal GST_RATE_ELECTRIC_VEHICLE = new BigDecimal("5.00");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceSequenceRepository sequenceRepository;
    private final CustomerVehicleRepository vehicleRepository;
    private final CustomerAddressRepository addressRepository;
    private final CustomerService customerService;
    private final CustomerActivityService activityService;
    private final InvoicePdfRenderer pdfRenderer;
    private final EmployeeService employeeService;

    /** Issues the invoice for a scooter. A scooter has at most one issued invoice; cancel it to issue a new one. */
    @Transactional
    public InvoiceResponse issue(Long customerId, Long vehicleId, InvoiceRequest r) {
        CustomerVehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
        if (!vehicle.soldByMahadevEv()) {
            log.debug("Vehicle {} is sold by {}; invoice refused", vehicleId, vehicle.getSoldBy());
            throw new BusinessRuleException("This scooter was bought outside, so Mahadev EV cannot issue its purchase bill");
        }
        invoiceRepository.findByVehicleIdOrderByIdDesc(vehicleId).stream()
                .filter(i -> i.getStatus() == InvoiceStatus.ISSUED).findFirst()
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("This scooter already has invoice " + existing.getInvoiceNumber()
                            + "; cancel it first to issue a new one");
                });

        Invoice invoice = new Invoice();
        invoice.setCustomer(vehicle.getCustomer());
        invoice.setVehicle(vehicle);
        invoice.setInvoiceDate(r.invoiceDate());
        copyCustomer(invoice, vehicle.getCustomer());
        copyVehicle(invoice, vehicle);
        applyAmounts(invoice, r);
        invoice.setPaymentMode(clean(r.paymentMode()));
        if (r.soldById() != null) {
            Employee seller = employeeService.forAssignment(r.soldById(), null, "the seller");
            invoice.setSoldBy(seller);
            invoice.setSoldByName(seller.getFullName());
        }
        invoice.setRemarks(clean(r.remarks()));
        invoice.setInvoiceNumber(nextNumber(r.invoiceDate()));
        invoice = invoiceRepository.save(invoice);

        activityService.record(vehicle.getCustomer(), ActivityType.INVOICE_GENERATED,
                "Invoice " + invoice.getInvoiceNumber() + " issued for " + invoice.getModelName()
                        + " (on-road Rs. " + invoice.getGrandTotal().toPlainString() + ")", "INVOICE", invoice.getId());
        log.info("Invoice {} (id {}) issued for vehicle {} (customer {}), total {}", invoice.getInvoiceNumber(),
                invoice.getId(), vehicleId, customerId, invoice.getGrandTotal());
        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse cancel(Long invoiceId, String reason) {
        Invoice invoice = find(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.ISSUED) {
            throw new BusinessRuleException("Invoice " + invoice.getInvoiceNumber() + " is already cancelled");
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setCancelledAt(Instant.now());
        invoice.setCancelReason(reason.trim());
        activityService.record(invoice.getCustomer(), ActivityType.INVOICE_CANCELLED,
                "Invoice " + invoice.getInvoiceNumber() + " cancelled: " + invoice.getCancelReason(), "INVOICE", invoiceId);
        log.info("Invoice {} (id {}) cancelled, reason length {}", invoice.getInvoiceNumber(), invoiceId,
                invoice.getCancelReason().length());
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(Long invoiceId) {
        log.debug("Loading invoice {}", invoiceId);
        return toResponse(find(invoiceId));
    }

    @Transactional(readOnly = true)
    public byte[] pdf(Long invoiceId, InvoiceCopy copy) {
        log.debug("Rendering {} copy of invoice {}", copy, invoiceId);
        return pdfRenderer.render(find(invoiceId), copy);
    }

    /** e.g. MEV-2026-27-0001-RTO.pdf */
    @Transactional(readOnly = true)
    public String fileName(Long invoiceId, InvoiceCopy copy) {
        return find(invoiceId).getInvoiceNumber().replace('/', '-') + "-" + copy.fileSuffix() + ".pdf";
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> forCustomer(Long customerId) {
        log.debug("Listing invoices of customer {}", customerId);
        customerService.getEntity(customerId);
        List<InvoiceResponse> invoices = invoiceRepository.findByCustomerIdOrderByInvoiceDateDescIdDesc(customerId).stream()
                .map(InvoiceService::toResponse).toList();
        log.debug("Customer {} has {} invoice(s)", customerId, invoices.size());
        return invoices;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> forVehicle(Long customerId, Long vehicleId) {
        log.debug("Listing invoices of vehicle {} (customer {})", vehicleId, customerId);
        vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
        List<InvoiceResponse> invoices = invoiceRepository.findByVehicleIdOrderByIdDesc(vehicleId).stream()
                .map(InvoiceService::toResponse).toList();
        log.debug("Vehicle {} has {} invoice(s)", vehicleId, invoices.size());
        return invoices;
    }

    /** Issued invoices of several customers in one call, newest first, keyed by customer id. */
    @Transactional(readOnly = true)
    public Map<Long, List<InvoiceLink>> issuedByCustomers(Collection<Long> customerIds) {
        log.debug("Loading issued invoices of {} customer(s)", customerIds.size());
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<InvoiceLink>> links = invoiceRepository.findByCustomerIdInAndStatusOrderByInvoiceDateDescIdDesc(customerIds, InvoiceStatus.ISSUED)
                .stream()
                .collect(Collectors.groupingBy(i -> i.getCustomer().getId(), LinkedHashMap::new,
                        Collectors.mapping(i -> new InvoiceLink(i.getId(), i.getInvoiceNumber(), i.getInvoiceDate(),
                                i.getModelName(), i.getGrandTotal(), pdfUrl(i, InvoiceCopy.RTO),
                                pdfUrl(i, InvoiceCopy.CUSTOMER)), Collectors.toList())));
        log.debug("{} of {} customer(s) have issued invoices", links.size(), customerIds.size());
        return links;
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> search(String query, InvoiceStatus status, Long customerId,
                                                LocalDate from, LocalDate to, Pageable pageable) {
        List<Specification<Invoice>> filters = new ArrayList<>();
        String text = clean(query);
        log.debug("Searching invoices: text present {} (length {}), status {}, customer {}, from {} to {}, page {}",
                text != null, text == null ? 0 : text.length(), status, customerId, from, to, pageable);
        if (text != null) {
            String like = "%" + text.toLowerCase(Locale.ROOT) + "%";
            String compact = "%" + text.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT) + "%";
            filters.add((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("invoiceNumber")), like),
                    cb.like(cb.lower(root.get("customerName")), like),
                    cb.like(cb.lower(root.get("customerCode")), like),
                    cb.like(root.get("customerMobile"), like),
                    cb.like(cb.lower(root.get("modelName")), like),
                    cb.like(root.get("chassisNumber"), compact),
                    cb.like(root.get("registrationNumber"), compact)));
        }
        if (status != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (customerId != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("customer").get("id"), customerId));
        }
        if (from != null) {
            filters.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("invoiceDate"), from));
        }
        if (to != null) {
            filters.add((root, q, cb) -> cb.lessThanOrEqualTo(root.get("invoiceDate"), to));
        }
        var page = invoiceRepository.findAll(Specification.allOf(filters), pageable);
        log.debug("Invoice search found {} of {} match(es)", page.getNumberOfElements(), page.getTotalElements());
        return PageResponse.of(page, InvoiceService::toResponse);
    }

    private Invoice find(Long invoiceId) {
        return invoiceRepository.findById(invoiceId).orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));
    }

    /** MEV/2026-27/0001: numbering restarts every financial year. The year's row is locked while the number is taken. */
    private String nextNumber(LocalDate invoiceDate) {
        String year = InvoiceMath.financialYear(invoiceDate);
        InvoiceSequence sequence = sequenceRepository.lockYear(year)
                .orElseGet(() -> {
                    log.debug("No invoice number sequence for financial year {}; creating it", year);
                    return sequenceRepository.saveAndFlush(new InvoiceSequence(year));
                });
        log.debug("Invoice number sequence for financial year {} locked at {}", year, sequence.getLastNumber());
        sequence.setLastNumber(sequence.getLastNumber() + 1);
        String number = "MEV/%s/%04d".formatted(year, sequence.getLastNumber());
        log.info("Invoice number {} allocated for financial year {}", number, year);
        return number;
    }

    private void copyCustomer(Invoice invoice, Customer c) {
        invoice.setCustomerCode(c.getCustomerCode());
        invoice.setCustomerName(c.getFullName());
        if (c.getRelationType() != null) {
            invoice.setRelationLabel(c.getRelationType() == RelationType.HUSBAND ? "W/O" : "S/O, D/O");
            invoice.setRelativeName(c.getRelativeName());
        }
        invoice.setCustomerMobile(c.getPrimaryMobile());
        invoice.setCustomerEmail(c.getEmail());
        invoice.setBusinessName(c.getBusinessName());
        invoice.setCustomerGstin(c.getGstin());
        invoice.setBillingAddress(addressRepository.findFirstByCustomerIdAndPrimaryAddressTrue(c.getId())
                .map(InvoiceService::formatAddress).orElse(null));
    }

    private static void copyVehicle(Invoice invoice, CustomerVehicle v) {
        invoice.setModelName(v.getModelName());
        invoice.setColor(v.getColor());
        invoice.setVehicleCategory(v.getCategory() == null ? null : v.getCategory().name());
        invoice.setManufactureYear(v.getManufactureYear());
        invoice.setChassisNumber(v.getChassisNumber());
        invoice.setMotorNumber(v.getMotorNumber());
        invoice.setBatteryNumber(v.getBatteryNumber());
        invoice.setChargerNumber(v.getChargerNumber());
        invoice.setRegistrationNumber(v.getRegistrationNumber());
        String battery = Stream.of(
                        v.getBatteryType() == null ? null : v.getBatteryType().name().replace('_', '-'),
                        v.getBatteryCapacityKwh() == null ? null : v.getBatteryCapacityKwh().stripTrailingZeros().toPlainString() + " kWh",
                        v.getBatteryVoltage() == null ? null : v.getBatteryVoltage() + " V")
                .filter(s -> s != null).collect(Collectors.joining(", "));
        invoice.setBatteryDescription(battery.isEmpty() ? null : battery);
        invoice.setMotorPowerWatts(v.getMotorPowerWatts());
        invoice.setVehicleWarrantyUntil(v.getVehicleWarrantyUntil());
        invoice.setBatteryWarrantyUntil(v.getBatteryWarrantyUntil());
        invoice.setInsurancePolicyNumber(v.getInsurancePolicyNumber());
    }

    /**
     * Only the two prices are entered. GST is worked out from the ex-showroom price (kept for the records, not
     * printed); the other charges are 0 and the grand total is the on-road price.
     */
    private static void applyAmounts(Invoice invoice, InvoiceRequest r) {
        BigDecimal price = money(r.exShowroomPrice());
        BigDecimal rate = GST_RATE_ELECTRIC_VEHICLE;
        BigDecimal taxable = InvoiceMath.taxableValue(price, rate);
        BigDecimal gst = price.subtract(taxable);
        BigDecimal cgst = gst.divide(BigDecimal.valueOf(2), 2, java.math.RoundingMode.HALF_UP);
        invoice.setExShowroomPrice(price);
        invoice.setGstRate(rate);
        invoice.setTaxableValue(taxable);
        invoice.setCgstAmount(cgst);
        invoice.setSgstAmount(gst.subtract(cgst));
        invoice.setRegistrationCharges(BigDecimal.ZERO);
        invoice.setInsuranceAmount(BigDecimal.ZERO);
        invoice.setAccessoriesAmount(BigDecimal.ZERO);
        invoice.setDiscount(BigDecimal.ZERO);
        invoice.setOnRoadPrice(money(r.onRoadPrice()));
        invoice.setGrandTotal(invoice.getOnRoadPrice());
    }

    private static String formatAddress(CustomerAddress a) {
        return Stream.of(a.getLine1(), a.getLine2(), a.getLandmark(), a.getCity(),
                        a.getState() + " - " + a.getPinCode())
                .filter(s -> s != null && !s.isBlank()).collect(Collectors.joining(", "));
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String pdfUrl(Invoice i, InvoiceCopy copy) {
        return "/api/invoices/" + i.getId() + "/pdf?copy=" + copy.name();
    }

    static InvoiceResponse toResponse(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getInvoiceDate(), i.getStatus(),
                i.getCustomer().getId(), i.getVehicle().getId(),
                i.getCustomerCode(), i.getCustomerName(), i.getRelationLabel(), i.getRelativeName(), i.getCustomerMobile(),
                i.getCustomerEmail(), i.getBusinessName(), i.getCustomerGstin(), i.getBillingAddress(),
                i.getModelName(), i.getColor(), i.getVehicleCategory(), i.getManufactureYear(), i.getChassisNumber(),
                i.getMotorNumber(), i.getBatteryNumber(), i.getChargerNumber(), i.getRegistrationNumber(),
                i.getBatteryDescription(), i.getMotorPowerWatts(), i.getVehicleWarrantyUntil(), i.getBatteryWarrantyUntil(),
                i.getExShowroomPrice(), i.getGstRate(), i.getTaxableValue(), i.getCgstAmount(), i.getSgstAmount(),
                i.getRegistrationCharges(), i.getInsuranceAmount(), i.getAccessoriesAmount(), i.getDiscount(),
                i.getGrandTotal(), i.customerPrice(), i.getPaymentMode(),
                i.getSoldBy() == null ? null : i.getSoldBy().getId(), i.getSoldByName(), i.getRemarks(), i.getCancelledAt(),
                i.getCancelReason(), pdfUrl(i, InvoiceCopy.RTO), pdfUrl(i, InvoiceCopy.CUSTOMER), i.getCreatedAt());
    }
}
