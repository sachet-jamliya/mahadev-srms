package com.mahadev.srms.workshop.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.service.CustomerActivityService;
import com.mahadev.srms.customer.service.CustomerService;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import com.mahadev.srms.vehicle.service.CustomerVehicleService;
import com.mahadev.srms.workshop.config.WorkshopProperties;
import com.mahadev.srms.workshop.dto.QuickServiceJobRequest;
import com.mahadev.srms.workshop.dto.ServiceJobRequest;
import com.mahadev.srms.workshop.dto.ServiceJobResponse;
import com.mahadev.srms.workshop.dto.ServiceJobStatusRequest;
import com.mahadev.srms.workshop.dto.ServiceJobUpdateRequest;
import com.mahadev.srms.workshop.dto.ServicePartRequest;
import com.mahadev.srms.workshop.dto.VehicleServiceStatus;
import com.mahadev.srms.workshop.entity.ServiceJob;
import com.mahadev.srms.workshop.entity.ServiceJobPart;
import com.mahadev.srms.workshop.entity.ServiceJobSequence;
import com.mahadev.srms.workshop.repository.ServiceJobRepository;
import com.mahadev.srms.workshop.repository.ServiceJobSequenceRepository;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/** Job cards: opening a scooter's workshop visit, moving it through its statuses, and its free services. */
@Service
@RequiredArgsConstructor
public class ServiceJobService {

    static final ZoneId SHOWROOM_TIME = ZoneId.of("Asia/Kolkata");

    private final ServiceJobRepository jobRepository;
    private final ServiceJobSequenceRepository sequenceRepository;
    private final CustomerVehicleRepository vehicleRepository;
    private final CustomerVehicleService vehicleService;
    private final CustomerService customerService;
    private final CustomerActivityService activityService;
    private final ServiceJobPdfRenderer pdfRenderer;
    private final WorkshopProperties workshop;

    @Transactional
    public ServiceJobResponse open(Long customerId, Long vehicleId, ServiceJobRequest r) {
        CustomerVehicle vehicle = findVehicle(customerId, vehicleId);
        jobRepository.findByVehicleIdAndStatusIn(vehicleId, activeStatuses()).stream().findFirst().ifPresent(j -> {
            throw new BusinessRuleException("This scooter is already in the workshop on job " + j.getJobNumber()
                    + "; deliver or cancel it first");
        });

        ServiceJob job = new ServiceJob();
        job.setCustomer(vehicle.getCustomer());
        job.setVehicle(vehicle);
        job.setType(r.type());
        job.setDateIn(r.dateIn());
        job.setOdometerKm(r.odometerKm());
        job.setComplaints(r.complaints().trim());
        job.setMechanicName(clean(r.mechanicName()));
        job.setPromisedDate(promised(r.promisedDate(), r.dateIn()));
        if (r.type() == ServiceJob.Type.FREE_SERVICE) {
            job.setFreeServiceNumber(freeServiceNumber(vehicle, r.freeServiceNumber()));
        }
        // Labour is entered per job for every type; a free service left blank starts at the usual charge.
        job.setLabourCharge(r.labourCharge() == null && r.type() == ServiceJob.Type.FREE_SERVICE
                ? workshop.freeServiceLabourCharge() : money(r.labourCharge()));
        job.setJobNumber(nextNumber(r.dateIn()));
        if (r.parts() != null) {
            setParts(job, r.parts());
        }
        job = jobRepository.save(job);

        activityService.record(vehicle.getCustomer(), ActivityType.SERVICE_JOB_OPENED,
                "Service job " + job.getJobNumber() + " opened: " + describe(job), "SERVICE_JOB", job.getId());
        return toResponse(job);
    }

    /** Adds a walk-in scooter (and its new owner) that is not in the system yet, then opens its job. */
    @Transactional
    public ServiceJobResponse quickOpen(QuickServiceJobRequest r) {
        Long customerId = r.customerId();
        if (customerId == null) {
            if (r.customer() == null) {
                throw new BusinessRuleException("Pick an existing customer or enter the new customer's name and mobile");
            }
            customerId = customerService.create(r.customer()).id();
        }
        Long vehicleId = vehicleService.add(customerId, r.vehicle()).id();
        return open(customerId, vehicleId, r.job());
    }

    @Transactional
    public ServiceJobResponse update(Long jobId, ServiceJobUpdateRequest r) {
        ServiceJob job = find(jobId);
        if (!job.getStatus().active()) {
            throw new BusinessRuleException("Job " + job.getJobNumber() + " is " + label(job.getStatus()) + " and can no longer be changed");
        }
        job.setOdometerKm(r.odometerKm());
        job.setComplaints(r.complaints().trim());
        job.setWorkDone(clean(r.workDone()));
        job.setMechanicName(clean(r.mechanicName()));
        job.setPromisedDate(promised(r.promisedDate(), job.getDateIn()));
        job.setLabourCharge(money(r.labourCharge()));
        if (r.parts() != null) {
            setParts(job, r.parts());
        }
        return toResponse(job);
    }

    @Transactional
    public ServiceJobResponse changeStatus(Long jobId, ServiceJobStatusRequest r) {
        ServiceJob job = find(jobId);
        ServiceJob.Status to = r.status();
        if (!job.getStatus().next().contains(to)) {
            throw new BusinessRuleException("Job " + job.getJobNumber() + " is " + label(job.getStatus())
                    + " and cannot be moved to " + label(to));
        }
        Instant now = Instant.now();
        switch (to) {
            case READY -> job.setReadyAt(now);
            case DELIVERED -> {
                job.setDeliveredAt(now);
                activityService.record(job.getCustomer(), ActivityType.SERVICE_JOB_DELIVERED,
                        "Service job " + job.getJobNumber() + " delivered: " + describe(job), "SERVICE_JOB", job.getId());
            }
            case CANCELLED -> {
                String reason = clean(r.reason());
                if (reason == null) {
                    throw new BusinessRuleException("Give a reason for cancelling job " + job.getJobNumber());
                }
                job.setCancelledAt(now);
                job.setCancelReason(reason);
                activityService.record(job.getCustomer(), ActivityType.SERVICE_JOB_CANCELLED,
                        "Service job " + job.getJobNumber() + " cancelled: " + reason, "SERVICE_JOB", job.getId());
            }
            case OPEN, IN_PROGRESS -> job.setReadyAt(null);
        }
        job.setStatus(to);
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public ServiceJobResponse get(Long jobId) {
        return toResponse(find(jobId));
    }

    @Transactional(readOnly = true)
    public List<ServiceJobResponse> forVehicle(Long customerId, Long vehicleId) {
        findVehicle(customerId, vehicleId);
        return jobRepository.findByVehicleIdOrderByDateInDescIdDesc(vehicleId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ServiceJobResponse> search(String query, ServiceJob.Status status, boolean activeOnly,
                                                   ServiceJob.Type type, Pageable pageable) {
        List<Specification<ServiceJob>> filters = new ArrayList<>();
        String text = clean(query);
        if (text != null) {
            filters.add(matchesText(text));
        }
        if (status != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("status"), status));
        } else if (activeOnly) {
            filters.add((root, q, cb) -> root.get("status").in(activeStatuses()));
        }
        if (type != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("type"), type));
        }
        return PageResponse.of(jobRepository.findAll(Specification.allOf(filters), pageable), this::toResponse);
    }

    /** Number of jobs in each status, every status present (0 when none). */
    @Transactional(readOnly = true)
    public Map<ServiceJob.Status, Long> counts() {
        Map<ServiceJob.Status, Long> counts = new EnumMap<>(ServiceJob.Status.class);
        for (ServiceJob.Status s : ServiceJob.Status.values()) {
            counts.put(s, 0L);
        }
        for (Object[] row : jobRepository.countByStatus()) {
            counts.put((ServiceJob.Status) row[0], (Long) row[1]);
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public VehicleServiceStatus status(Long customerId, Long vehicleId) {
        CustomerVehicle v = findVehicle(customerId, vehicleId);
        LocalDate today = LocalDate.now(SHOWROOM_TIME);
        List<ServiceJob> jobs = jobRepository.findByVehicleIdOrderByDateInDescIdDesc(vehicleId);

        List<VehicleServiceStatus.FreeService> free = new ArrayList<>();
        Integer next = null;
        if (v.soldByMahadevEv()) {
            List<Integer> months = workshop.freeServiceMonths();
            for (int i = 0; i < months.size(); i++) {
                int number = i + 1;
                LocalDate due = v.getPurchaseDate().plusMonths(months.get(i));
                Optional<ServiceJob> used = freeServiceJob(jobs, number);
                String state = used.isPresent() ? "USED" : due.isAfter(today) ? "UPCOMING" : "DUE";
                if (used.isEmpty() && next == null) {
                    next = number;
                }
                free.add(new VehicleServiceStatus.FreeService(number, due, state, used.map(ServiceJobService::link).orElse(null)));
            }
        }
        VehicleServiceStatus.JobLink active = jobs.stream().filter(j -> j.getStatus().active()).findFirst()
                .map(ServiceJobService::link).orElse(null);
        return new VehicleServiceStatus(v.soldByMahadevEv() ? CustomerVehicle.SoldBy.MAHADEV_EV : CustomerVehicle.SoldBy.OUTSIDE,
                v.getPurchaseDate(), warranty(v.getVehicleWarrantyUntil(), today), warranty(v.getBatteryWarrantyUntil(), today),
                free, next, workshop.freeServiceLabourCharge(), active);
    }

    @Transactional(readOnly = true)
    public byte[] jobCardPdf(Long jobId) {
        return pdfRenderer.jobCard(find(jobId));
    }

    /** The service bill, once the work is done (ready or delivered). */
    @Transactional(readOnly = true)
    public byte[] billPdf(Long jobId) {
        ServiceJob job = find(jobId);
        if (!billable(job)) {
            throw new BusinessRuleException("The bill for job " + job.getJobNumber() + " is available once the job is marked ready");
        }
        return pdfRenderer.bill(job);
    }

    /** e.g. SRV-2026-27-0001-Bill.pdf */
    @Transactional(readOnly = true)
    public String billFileName(Long jobId) {
        return find(jobId).getJobNumber().replace('/', '-') + "-Bill.pdf";
    }

    private static boolean billable(ServiceJob job) {
        return job.getStatus() == ServiceJob.Status.READY || job.getStatus() == ServiceJob.Status.DELIVERED;
    }

    /** e.g. SRV-2026-27-0001-JobCard.pdf */
    @Transactional(readOnly = true)
    public String jobCardFileName(Long jobId) {
        return find(jobId).getJobNumber().replace('/', '-') + "-JobCard.pdf";
    }

    // ---- rules --------------------------------------------------------------------------------------------

    /** Free services belong to scooters sold by Mahadev EV; each one can be used once. */
    private int freeServiceNumber(CustomerVehicle v, Integer requested) {
        if (!v.soldByMahadevEv()) {
            throw new BusinessRuleException("Free services are only for scooters sold by Mahadev EV; open a paid service instead");
        }
        List<ServiceJob> jobs = jobRepository.findByVehicleIdOrderByDateInDescIdDesc(v.getId());
        int count = workshop.freeServiceCount();
        if (requested != null) {
            if (requested > count) {
                throw new BusinessRuleException("There are only " + count + " free services");
            }
            freeServiceJob(jobs, requested).ifPresent(j -> {
                throw new BusinessRuleException("Free service " + requested + " was already used on job " + j.getJobNumber());
            });
            return requested;
        }
        TreeSet<Integer> unused = new TreeSet<>();
        for (int n = 1; n <= count; n++) {
            unused.add(n);
        }
        jobs.stream().filter(j -> j.getStatus() != ServiceJob.Status.CANCELLED && j.getFreeServiceNumber() != null)
                .forEach(j -> unused.remove(j.getFreeServiceNumber()));
        if (unused.isEmpty()) {
            throw new BusinessRuleException("All " + count + " free services of this scooter are used; open a paid service instead");
        }
        return unused.first();
    }

    /** Replaces the job's part lines, numbered in the order given. */
    private static void setParts(ServiceJob job, List<ServicePartRequest> lines) {
        job.getParts().clear();
        int lineNo = 1;
        for (ServicePartRequest line : lines) {
            ServiceJobPart part = new ServiceJobPart();
            part.setJob(job);
            part.setLineNo(lineNo++);
            part.setName(line.name().trim());
            part.setPartNumber(clean(line.partNumber()));
            part.setQuantity(line.quantity());
            part.setUnitPrice(money(line.unitPrice()));
            boolean warranty = Boolean.TRUE.equals(line.underWarranty());
            part.setUnderWarranty(warranty);
            part.setAmount(warranty ? BigDecimal.ZERO.setScale(2)
                    : money(line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()))));
            job.getParts().add(part);
        }
    }

    private static Optional<ServiceJob> freeServiceJob(List<ServiceJob> jobs, int number) {
        return jobs.stream().filter(j -> j.getType() == ServiceJob.Type.FREE_SERVICE
                && j.getStatus() != ServiceJob.Status.CANCELLED && Integer.valueOf(number).equals(j.getFreeServiceNumber())).findFirst();
    }

    private static LocalDate promised(LocalDate promised, LocalDate dateIn) {
        if (promised != null && promised.isBefore(dateIn)) {
            throw new BusinessRuleException("Promised date cannot be before the date the scooter came in");
        }
        return promised;
    }

    /** SRV/2026-27/0001: numbering restarts every financial year. The year's row is locked while the number is taken. */
    private String nextNumber(LocalDate dateIn) {
        int start = dateIn.getMonthValue() >= 4 ? dateIn.getYear() : dateIn.getYear() - 1;
        String year = "%d-%02d".formatted(start, (start + 1) % 100);
        ServiceJobSequence sequence = sequenceRepository.lockYear(year)
                .orElseGet(() -> sequenceRepository.saveAndFlush(new ServiceJobSequence(year)));
        sequence.setLastNumber(sequence.getLastNumber() + 1);
        return "SRV/%s/%04d".formatted(year, sequence.getLastNumber());
    }

    // ---- helpers ------------------------------------------------------------------------------------------

    private ServiceJob find(Long jobId) {
        return jobRepository.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Service job", jobId));
    }

    private CustomerVehicle findVehicle(Long customerId, Long vehicleId) {
        return vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
    }

    private static EnumSet<ServiceJob.Status> activeStatuses() {
        return EnumSet.of(ServiceJob.Status.OPEN, ServiceJob.Status.IN_PROGRESS, ServiceJob.Status.READY);
    }

    private static VehicleServiceStatus.Warranty warranty(LocalDate until, LocalDate today) {
        return new VehicleServiceStatus.Warranty(until, until != null && !until.isBefore(today));
    }

    private static VehicleServiceStatus.JobLink link(ServiceJob j) {
        return new VehicleServiceStatus.JobLink(j.getId(), j.getJobNumber());
    }

    static String typeLabel(ServiceJob j) {
        return switch (j.getType()) {
            case FREE_SERVICE -> "Free service " + j.getFreeServiceNumber();
            case PAID_SERVICE -> "Paid service";
            case REPAIR -> "Repair";
            case WARRANTY_CLAIM -> "Warranty claim";
            case ACCIDENT -> "Accident repair";
        };
    }

    private static String describe(ServiceJob j) {
        CustomerVehicle v = j.getVehicle();
        return typeLabel(j) + " for " + v.getModelName() + " ("
                + (v.getRegistrationNumber() != null ? v.getRegistrationNumber() : v.getChassisNumber()) + ")";
    }

    private static String label(ServiceJob.Status s) {
        return s.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Specification<ServiceJob> matchesText(String text) {
        String like = "%" + text.toLowerCase(Locale.ROOT) + "%";
        String compact = "%" + text.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT) + "%";
        return (root, query, cb) -> {
            var customer = root.join("customer", JoinType.INNER);
            var vehicle = root.join("vehicle", JoinType.INNER);
            return cb.or(
                    cb.like(cb.lower(root.get("jobNumber")), like),
                    cb.like(cb.lower(customer.get("fullName")), like),
                    cb.like(customer.get("primaryMobile"), like),
                    cb.like(cb.lower(customer.get("customerCode")), like),
                    cb.like(cb.lower(vehicle.get("modelName")), like),
                    cb.like(vehicle.get("chassisNumber"), compact),
                    cb.like(vehicle.get("registrationNumber"), compact));
        };
    }

    ServiceJobResponse toResponse(ServiceJob j) {
        var c = j.getCustomer();
        var v = j.getVehicle();
        return new ServiceJobResponse(j.getId(), j.getJobNumber(), j.getStatus(), j.getStatus().next(), j.getType(),
                j.getFreeServiceNumber(), j.getDateIn(), j.getOdometerKm(), j.getComplaints(), j.getWorkDone(),
                j.getMechanicName(), j.getPromisedDate(), j.getLabourCharge(),
                j.getParts().stream().map(p -> new ServiceJobResponse.Part(p.getId(), p.getName(), p.getPartNumber(),
                        p.getQuantity(), p.getUnitPrice(), p.isUnderWarranty(), p.getAmount())).toList(),
                j.partsTotal(), j.totalAmount(), j.getReadyAt(), j.getDeliveredAt(),
                j.getCancelledAt(), j.getCancelReason(),
                new ServiceJobResponse.Owner(c.getId(), c.getCustomerCode(), c.getFullName(), c.getPrimaryMobile()),
                new ServiceJobResponse.Scooter(v.getId(), v.getModelName(), v.getColor(), v.getChassisNumber(),
                        v.getRegistrationNumber(), v.soldByMahadevEv() ? CustomerVehicle.SoldBy.MAHADEV_EV : CustomerVehicle.SoldBy.OUTSIDE),
                "/api/service-jobs/" + j.getId() + "/pdf",
                billable(j) ? "/api/service-jobs/" + j.getId() + "/bill" : null, j.getCreatedAt());
    }
}
