package com.mahadev.srms.employee.controller;

import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.employee.dto.EmployeeOption;
import com.mahadev.srms.employee.dto.EmployeeRequest;
import com.mahadev.srms.employee.dto.EmployeeResponse;
import com.mahadev.srms.employee.dto.EmployeeStatusRequest;
import com.mahadev.srms.employee.dto.EmployeeWorkResponse;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.employee.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        log.debug("POST employee");
        EmployeeResponse created = employeeService.create(request);
        return ResponseEntity.created(URI.create("/api/employees/" + created.id())).body(created);
    }

    /** Lists employees. {@code q} matches name, employee code or mobile. */
    @GetMapping
    public PageResponse<EmployeeResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Employee.Status status,
            @RequestParam(required = false) Employee.Designation designation,
            @PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable) {
        log.debug("GET employees (status {}, designation {}, page {})", status, designation, pageable);
        return employeeService.search(q, status, designation, pageable);
    }

    /** Active employees, for the "Sold by" and "Mechanic" dropdowns. */
    @GetMapping("/active")
    public List<EmployeeOption> active() {
        return employeeService.activeOptions();
    }

    @GetMapping("/{employeeId}")
    public EmployeeResponse get(@PathVariable Long employeeId) {
        return employeeService.get(employeeId);
    }

    @PutMapping("/{employeeId}")
    public EmployeeResponse update(@PathVariable Long employeeId, @Valid @RequestBody EmployeeRequest request) {
        log.debug("PUT employee {}", employeeId);
        return employeeService.update(employeeId, request);
    }

    /** Marks an employee as left (with the last working day) or active again. Employees are never deleted. */
    @PatchMapping("/{employeeId}/status")
    public EmployeeResponse changeStatus(@PathVariable Long employeeId, @Valid @RequestBody EmployeeStatusRequest request) {
        log.debug("PATCH employee {} status to {}", employeeId, request.status());
        return employeeService.changeStatus(employeeId, request);
    }

    /** Scooters sold and service jobs worked on. */
    @GetMapping("/{employeeId}/work")
    public EmployeeWorkResponse work(@PathVariable Long employeeId) {
        return employeeService.work(employeeId);
    }

    /** Joining letter PDF; {@code ?inline=true} opens it in the browser. */
    @GetMapping("/{employeeId}/joining-letter")
    public ResponseEntity<byte[]> joiningLetter(@PathVariable Long employeeId,
                                                @RequestParam(defaultValue = "false") boolean inline) {
        return pdf(employeeService.joiningLetter(employeeId), inline);
    }

    /** Relieving letter PDF, once the employee is marked as left; {@code ?inline=true} opens it in the browser. */
    @GetMapping("/{employeeId}/relieving-letter")
    public ResponseEntity<byte[]> relievingLetter(@PathVariable Long employeeId,
                                                  @RequestParam(defaultValue = "false") boolean inline) {
        return pdf(employeeService.relievingLetter(employeeId), inline);
    }

    private static ResponseEntity<byte[]> pdf(EmployeeService.Letter letter, boolean inline) {
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(letter.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(letter.pdf());
    }
}
