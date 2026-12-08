package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.AddressType;

public record AddressResponse(
        Long id,
        AddressType addressType,
        String line1,
        String line2,
        String landmark,
        String city,
        String state,
        String pinCode,
        boolean primary
) {
}
