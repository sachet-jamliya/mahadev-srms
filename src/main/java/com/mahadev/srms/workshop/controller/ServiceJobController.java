package com.mahadev.srms.workshop.controller;

import com.mahadev.srms.common.web.PageResponse;
import com.mahadev.srms.workshop.dto.QuickServiceJobRequest;
import com.mahadev.srms.workshop.dto.ServiceJobRequest;
import com.mahadev.srms.workshop.dto.ServiceJobResponse;
import com.mahadev.srms.workshop.dto.ServiceJobStatusRequest;
import com.mahadev.srms.workshop.dto.ServiceJobUpdateRequest;
import com.mahadev.srms.workshop.dto.VehicleServiceStatus;
import com.mahadev.srms.workshop.entity.ServiceJob;
import com.mahadev.srms.workshop.service.ServiceJobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ServiceJobController {

    private final ServiceJobService jobService;

    /** Warranty, free services and current workshop job of a scooter. */
    @GetMapping("/api/customers/{customerId}/vehicles/{vehicleId}/service-status")
    public VehicleServiceStatus status(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        log.debug("GET service status of vehicle {} (customer {})", vehicleId, customerId);
        return jobService.status(customerId, vehicleId);
    }

    /** Service history of a scooter, newest first. */
    @GetMapping("/api/customers/{customerId}/vehicles/{vehicleId}/service-jobs")
    public List<ServiceJobResponse> forVehicle(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        log.debug("GET service jobs of vehicle {} (customer {})", vehicleId, customerId);
        return jobService.forVehicle(customerId, vehicleId);
    }

    @PostMapping("/api/customers/{customerId}/vehicles/{vehicleId}/service-jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceJobResponse open(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                   @Valid @RequestBody ServiceJobRequest request) {
        log.debug("POST open service job for vehicle {} (customer {}), type {}", vehicleId, customerId, request.type());
        return jobService.open(customerId, vehicleId, request);
    }

    /** Walk-in scooter not in the system yet: adds it (and a new customer if needed) and opens the job. */
    @PostMapping("/api/service-jobs/quick-open")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceJobResponse quickOpen(@Valid @RequestBody QuickServiceJobRequest request) {
        log.debug("POST quick-open walk-in service job, existing customer {}", request.customerId());
        return jobService.quickOpen(request);
    }

    /** Workshop board. {@code active=true} (without status) lists jobs still in the workshop. */
    @GetMapping("/api/service-jobs")
    public PageResponse<ServiceJobResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ServiceJob.Status status,
            @RequestParam(defaultValue = "false") boolean active,
            @RequestParam(required = false) ServiceJob.Type type,
            @PageableDefault(size = 20, sort = {"dateIn", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        log.debug("GET service jobs: text present {}, status {}, active {}, type {}, page {}",
                q != null && !q.isBlank(), status, active, type, pageable);
        return jobService.search(q, status, active, type, pageable);
    }

    @GetMapping("/api/service-jobs/counts")
    public Map<ServiceJob.Status, Long> counts() {
        log.debug("GET service job counts");
        return jobService.counts();
    }

    @GetMapping("/api/service-jobs/{jobId}")
    public ServiceJobResponse get(@PathVariable Long jobId) {
        log.debug("GET service job {}", jobId);
        return jobService.get(jobId);
    }

    @PutMapping("/api/service-jobs/{jobId}")
    public ServiceJobResponse update(@PathVariable Long jobId, @Valid @RequestBody ServiceJobUpdateRequest request) {
        log.debug("PUT service job {}", jobId);
        return jobService.update(jobId, request);
    }

    @PostMapping("/api/service-jobs/{jobId}/status")
    public ServiceJobResponse changeStatus(@PathVariable Long jobId, @Valid @RequestBody ServiceJobStatusRequest request) {
        log.debug("POST status {} for service job {}", request.status(), jobId);
        return jobService.changeStatus(jobId, request);
    }

    /** Job card PDF; {@code inline=true} opens it in the browser instead of downloading. */
    @GetMapping("/api/service-jobs/{jobId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long jobId, @RequestParam(defaultValue = "false") boolean inline) {
        log.debug("GET job card PDF of service job {} (inline {})", jobId, inline);
        byte[] pdf = jobService.jobCardPdf(jobId);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(jobService.jobCardFileName(jobId)).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdf);
    }

    @GetMapping("/api/service-jobs/{jobId}/bill")
    public ResponseEntity<byte[]> bill(@PathVariable Long jobId, @RequestParam(defaultValue = "false") boolean inline) {
        log.debug("GET service bill PDF of service job {} (inline {})", jobId, inline);
        byte[] pdf = jobService.billPdf(jobId);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(jobService.billFileName(jobId)).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdf);
    }
}
