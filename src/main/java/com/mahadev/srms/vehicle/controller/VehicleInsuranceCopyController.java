package com.mahadev.srms.vehicle.controller;

import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.service.VehicleInsuranceCopyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The customer's insurance policy copy (PDF) for one of their scooters. */
@Slf4j
@RestController
@RequestMapping("/api/customers/{customerId}/vehicles/{vehicleId}/insurance-copy")
@RequiredArgsConstructor
public class VehicleInsuranceCopyController {

    private final VehicleInsuranceCopyService service;

    /** Uploads (or replaces) the PDF as multipart field {@code file}; returns the updated scooter. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VehicleResponse upload(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                  @RequestPart("file") MultipartFile file) {
        log.debug("POST insurance copy for vehicle {} of customer {}, {} bytes", vehicleId, customerId, file.getSize());
        return service.upload(customerId, vehicleId, file);
    }

    /** The PDF; add {@code ?inline=true} to open it in the browser instead of downloading. */
    @GetMapping
    public ResponseEntity<Resource> download(@PathVariable Long customerId, @PathVariable Long vehicleId,
                                             @RequestParam(defaultValue = "false") boolean inline) {
        log.debug("GET insurance copy of vehicle {} (customer {}), inline {}", vehicleId, customerId, inline);
        VehicleInsuranceCopyService.InsuranceCopyFile file = service.download(customerId, vehicleId);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.fileName()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        log.debug("DELETE insurance copy of vehicle {} (customer {})", vehicleId, customerId);
        service.delete(customerId, vehicleId);
    }
}
