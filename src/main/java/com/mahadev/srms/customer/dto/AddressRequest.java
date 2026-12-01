package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        AddressType addressType,
        @NotBlank @Size(max = 255) String line1,
        @Size(max = 255) String line2,
        @Size(max = 150) String landmark,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String state,
        @NotBlank @Pattern(regexp = "^[1-9][0-9]{5}$", message = "must be a valid 6-digit PIN code") String pinCode,
        Boolean primary
) {
}
