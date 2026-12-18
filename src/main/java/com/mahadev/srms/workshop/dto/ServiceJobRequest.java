package com.mahadev.srms.workshop.dto;

import com.mahadev.srms.workshop.entity.ServiceJob;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

/**
 * Opens a job card. For a FREE_SERVICE job, {@code freeServiceNumber} may be left out (the next unused one is taken)
 * and a blank {@code labourCharge} takes the usual free-service charge. Labour can be changed on every job type.
 */
public record ServiceJobRequest(
        @NotNull ServiceJob.Type type,
        @Min(1) @Max(20) Integer freeServiceNumber,
        @NotNull @PastOrPresent LocalDate dateIn,
        @Min(0) @Max(500000) Integer odometerKm,
        @NotBlank @Size(max = 1000) String complaints,
        @Size(max = 100) String mechanicName,
        /** The mechanic picked from the employee list; when given, it replaces mechanicName. */
        Long mechanicId,
        LocalDate promisedDate,
        @DecimalMin("0") BigDecimal labourCharge,
        /** Parts fitted; on update the whole list is replaced. Null means none (open) or unchanged (update). */
        @Valid @Size(max = 50) List<ServicePartRequest> parts
) {
}
