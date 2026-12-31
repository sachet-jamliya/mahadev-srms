package com.mahadev.srms.employee.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.customer.entity.RelationType;
import com.mahadev.srms.employee.dto.EmployeeOption;
import com.mahadev.srms.employee.dto.EmployeeRequest;
import com.mahadev.srms.employee.dto.EmployeeResponse;
import com.mahadev.srms.employee.dto.EmployeeStatusRequest;
import com.mahadev.srms.employee.dto.EmployeeWorkResponse;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.employee.entity.EmployeeDocument;
import com.mahadev.srms.employee.repository.EmployeeDocumentRepository;
import com.mahadev.srms.employee.repository.EmployeeRepository;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.invoice.repository.InvoiceRepository;
import com.mahadev.srms.workshop.entity.ServiceJob;
import com.mahadev.srms.workshop.repository.ServiceJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Employee records: adding, editing, searching, marking as left, and what each one sold or serviced. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeDocumentRepository documentRepository;
    private final InvoiceRepository invoiceRepository;
    private final ServiceJobRepository jobRepository;
    private final EmployeeLetterPdfRenderer letterRenderer;
    private final ApplicationEventPublisher events;

    /** A letter PDF with its download name, e.g. EMP-0001_Ravi-Kumar_Joining-Letter.pdf */
    public record Letter(byte[] pdf, String fileName) {
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest r) {
        String mobile = r.primaryMobile().trim();
        if (employeeRepository.existsByPrimaryMobile(mobile)) {
            throw new DuplicateResourceException("An employee with mobile " + mobile + " already exists");
        }
        Employee employee = new Employee();
        apply(employee, r);
        employee.setStatus(Employee.Status.ACTIVE);
        employee = employeeRepository.saveAndFlush(employee);
        employee.setEmployeeCode("EMP-%04d".formatted(employee.getId()));
        log.info("Employee {} ({}) added as {}", employee.getId(), employee.getEmployeeCode(), employee.getDesignation());
        return toResponse(employee);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest r) {
        Employee employee = getEntity(id);
        String mobile = r.primaryMobile().trim();
        if (employeeRepository.existsByPrimaryMobileAndIdNot(mobile, id)) {
            throw new DuplicateResourceException("An employee with mobile " + mobile + " already exists");
        }
        apply(employee, r);
        if (employee.getLeavingDate() != null && employee.getLeavingDate().isBefore(employee.getJoiningDate())) {
            throw new BusinessRuleException("The joining date cannot be after the leaving date ("
                    + employee.getLeavingDate() + ")");
        }
        log.info("Employee {} ({}) updated", id, employee.getEmployeeCode());
        return toResponse(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return toResponse(getEntity(id));
    }

    /** Searches by name, employee code or mobile, optionally filtered by status and designation. */
    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(String query, Employee.Status status, Employee.Designation designation,
                                                 Pageable pageable) {
        List<Specification<Employee>> filters = new ArrayList<>();
        String text = clean(query);
        if (text != null) {
            String like = "%" + text.toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            filters.add((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("fullName")), like, '\\'),
                    cb.like(cb.lower(root.get("employeeCode")), like, '\\'),
                    cb.like(root.get("primaryMobile"), like, '\\'),
                    cb.like(root.get("alternateMobile"), like, '\\')));
        }
        if (status != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (designation != null) {
            filters.add((root, q, cb) -> cb.equal(root.get("designation"), designation));
        }
        Page<Employee> page = employeeRepository.findAll(Specification.allOf(filters), pageable);
        Set<Long> withPhoto = photoOwners(page.getContent().stream().map(Employee::getId).toList());
        log.debug("Employee search returned {} of {}", page.getNumberOfElements(), page.getTotalElements());
        return PageResponse.of(page, e -> toResponse(e, withPhoto.contains(e.getId())));
    }

    /** Active employees for the "Sold by" and "Mechanic" dropdowns, by name. */
    @Transactional(readOnly = true)
    public List<EmployeeOption> activeOptions() {
        return employeeRepository.findByStatusOrderByFullNameAsc(Employee.Status.ACTIVE).stream()
                .map(e -> new EmployeeOption(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getDesignation()))
                .toList();
    }

    @Transactional
    public EmployeeResponse changeStatus(Long id, EmployeeStatusRequest r) {
        Employee employee = getEntity(id);
        if (r.status() == Employee.Status.LEFT) {
            if (r.leavingDate() == null) {
                throw new BusinessRuleException("Enter the last working day (leavingDate)");
            }
            if (r.leavingDate().isBefore(employee.getJoiningDate())) {
                throw new BusinessRuleException("The leaving date cannot be before the joining date ("
                        + employee.getJoiningDate() + ")");
            }
            employee.setStatus(Employee.Status.LEFT);
            employee.setLeavingDate(r.leavingDate());
            employee.setLeavingReason(clean(r.reason()));
            events.publishEvent(new EmployeeLeftEvent(id));
            log.info("Employee {} ({}) marked as left on {}", id, employee.getEmployeeCode(), r.leavingDate());
        } else {
            // Rejoining: back to active; the earlier leaving details no longer apply.
            employee.setStatus(Employee.Status.ACTIVE);
            employee.setLeavingDate(null);
            employee.setLeavingReason(null);
            log.info("Employee {} ({}) is active again", id, employee.getEmployeeCode());
        }
        return toResponse(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeWorkResponse work(Long id) {
        getEntity(id);
        var sales = invoiceRepository.findTop10BySoldByIdOrderByInvoiceDateDescIdDesc(id).stream()
                .map(i -> new EmployeeWorkResponse.Sale(i.getId(), i.getInvoiceNumber(), i.getInvoiceDate(),
                        i.getStatus().name(), i.getCustomer().getId(), i.getCustomerName(), i.getModelName()))
                .toList();
        var jobs = jobRepository.findTop10ByMechanicIdOrderByDateInDescIdDesc(id).stream()
                .map(j -> new EmployeeWorkResponse.Job(j.getId(), j.getJobNumber(), j.getDateIn(), j.getStatus().name(),
                        j.getCustomer().getFullName(), j.getVehicle().getModelName()))
                .toList();
        return new EmployeeWorkResponse(
                invoiceRepository.countBySoldByIdAndStatus(id, InvoiceStatus.ISSUED),
                jobRepository.countByMechanicIdAndStatusNot(id, ServiceJob.Status.CANCELLED),
                sales, jobs);
    }

    @Transactional(readOnly = true)
    public Letter joiningLetter(Long id) {
        Employee e = getEntity(id);
        log.info("Joining letter of employee {} ({}) generated", id, e.getEmployeeCode());
        return new Letter(letterRenderer.joiningLetter(e), letterName(e, "Joining-Letter"));
    }

    @Transactional(readOnly = true)
    public Letter relievingLetter(Long id) {
        Employee e = getEntity(id);
        if (e.getStatus() != Employee.Status.LEFT || e.getLeavingDate() == null) {
            throw new BusinessRuleException("The relieving letter is available once " + e.getFullName()
                    + " is marked as left");
        }
        log.info("Relieving letter of employee {} ({}) generated", id, e.getEmployeeCode());
        return new Letter(letterRenderer.relievingLetter(e), letterName(e, "Relieving-Letter"));
    }

    private static String letterName(Employee e, String letter) {
        return StoredFileNames.generatedFile(e.getEmployeeCode(), e.getFullName(), letter) + ".pdf";
    }

    /** Loads an employee or throws 404. Used by invoices and service jobs too. */
    @Transactional(readOnly = true)
    public Employee getEntity(Long id) {
        return employeeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    /**
     * The employee to record as seller or mechanic. Someone who has left can stay on a record they are already on,
     * but cannot be newly picked.
     */
    @Transactional(readOnly = true)
    public Employee forAssignment(Long id, Employee current, String role) {
        Employee employee = getEntity(id);
        boolean unchanged = current != null && current.getId().equals(id);
        if (!employee.isActive() && !unchanged) {
            throw new BusinessRuleException(employee.getFullName() + " has left and cannot be picked as " + role);
        }
        return employee;
    }

    private static void apply(Employee e, EmployeeRequest r) {
        e.setFullName(r.fullName().trim());
        String relative = clean(r.relativeName());
        if (relative != null && r.relationType() == null) {
            throw new BusinessRuleException("relationType (FATHER or HUSBAND) is required when relativeName is given");
        }
        e.setRelativeName(relative);
        e.setRelationType(relative == null ? null : r.relationType());
        e.setGender(r.gender());
        e.setDateOfBirth(r.dateOfBirth());
        e.setPrimaryMobile(r.primaryMobile().trim());
        e.setAlternateMobile(clean(r.alternateMobile()));
        String email = clean(r.email());
        e.setEmail(email == null ? null : email.toLowerCase(Locale.ROOT));
        e.setAddressLine1(clean(r.addressLine1()));
        e.setAddressLine2(clean(r.addressLine2()));
        e.setCity(clean(r.city()));
        e.setState(clean(r.state()));
        e.setPinCode(clean(r.pinCode()));
        e.setEmergencyContactName(clean(r.emergencyContactName()));
        e.setEmergencyContactMobile(clean(r.emergencyContactMobile()));
        e.setDesignation(r.designation());
        e.setJoiningDate(r.joiningDate());
        e.setMonthlySalary(r.monthlySalary() == null ? null : r.monthlySalary().setScale(2, RoundingMode.HALF_UP));
        e.setRemarks(clean(r.remarks()));
        if (r.dateOfBirth() != null && !r.dateOfBirth().isBefore(r.joiningDate())) {
            throw new BusinessRuleException("The date of birth must be before the joining date");
        }
    }

    private Set<Long> photoOwners(List<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Set.of();
        }
        return documentRepository.findByEmployeeIdInAndDocumentType(employeeIds, EmployeeDocument.Type.PHOTO).stream()
                .map(d -> d.getEmployee().getId()).collect(Collectors.toSet());
    }

    EmployeeResponse toResponse(Employee e) {
        return toResponse(e, !documentRepository.findByEmployeeIdAndDocumentType(e.getId(), EmployeeDocument.Type.PHOTO).isEmpty());
    }

    private static EmployeeResponse toResponse(Employee e, boolean hasPhoto) {
        String base = "/api/employees/" + e.getId();
        return new EmployeeResponse(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getRelationType(),
                e.getRelativeName(), e.getGender(), e.getDateOfBirth(), e.getPrimaryMobile(), e.getAlternateMobile(),
                e.getEmail(), e.getAddressLine1(), e.getAddressLine2(), e.getCity(), e.getState(), e.getPinCode(),
                e.getEmergencyContactName(), e.getEmergencyContactMobile(), e.getDesignation(), e.getJoiningDate(),
                e.getMonthlySalary(), e.getStatus(), e.getLeavingDate(), e.getLeavingReason(), e.getRemarks(),
                base + "/joining-letter",
                e.getStatus() == Employee.Status.LEFT ? base + "/relieving-letter" : null,
                hasPhoto ? base + "/photo" : null,
                e.getCreatedAt());
    }

    /** "S/O" for a man's father, "D/O" for a woman's father, "W/O" for a husband; "S/O, D/O" when unknown. */
    static String relationLabel(Employee e) {
        if (e.getRelationType() == null) {
            return null;
        }
        if (e.getRelationType() == RelationType.HUSBAND) {
            return "W/O";
        }
        return switch (e.getGender() == null ? Employee.Gender.OTHER : e.getGender()) {
            case MALE -> "S/O";
            case FEMALE -> "D/O";
            case OTHER -> "S/O, D/O";
        };
    }

    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
