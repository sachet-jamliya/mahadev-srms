package com.mahadev.srms.workshop.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

/** Edits a job that is still in the workshop. The job type cannot change; cancel and open a new job instead. */
public record ServiceJobUpdateRequest(
        @Min(0) @Max(500000) Integer odometerKm,
        @NotBlank @Size(max = 1000) String complaints,
        @Size(max = 2000) String workDone,
        @Size(max = 100) String mechanicName,
        /** The mechanic picked from the employee list; when given, it replaces mechanicName. */
        Long mechanicId,
        LocalDate promisedDate,
        @DecimalMin("0") BigDecimal labourCharge,
        /** Parts fitted; on update the whole list is replaced. Null means none (open) or unchanged (update). */
        @Valid @Size(max = 50) List<ServicePartRequest> parts
) {
}
