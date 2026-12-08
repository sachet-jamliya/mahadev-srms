package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.customer.dto.ActivityResponse;
import com.mahadev.srms.customer.dto.AddressResponse;
import com.mahadev.srms.customer.dto.CustomerResponse;
import com.mahadev.srms.customer.dto.DocumentResponse;
import com.mahadev.srms.customer.dto.NoteResponse;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerActivity;
import com.mahadev.srms.customer.entity.CustomerAddress;
import com.mahadev.srms.customer.entity.CustomerDocument;
import com.mahadev.srms.customer.entity.CustomerNote;

final class CustomerMapper {

    private CustomerMapper() {
    }

    static CustomerResponse toResponse(Customer c, CustomerAddress primaryAddress) {
        return new CustomerResponse(
                c.getId(), c.getCustomerCode(), c.getFullName(), c.getPrimaryMobile(), c.getAlternateMobile(),
                c.getRelationType(), c.getRelativeName(),
                c.getEmail(), c.getDateOfBirth(), c.getCustomerType(), c.getBusinessName(), c.getGstin(),
                c.getStatus(), c.getCustomerSince(),
                primaryAddress == null ? null : toResponse(primaryAddress),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    static AddressResponse toResponse(CustomerAddress a) {
        return new AddressResponse(a.getId(), a.getAddressType(), a.getLine1(), a.getLine2(), a.getLandmark(),
                a.getCity(), a.getState(), a.getPinCode(), a.isPrimaryAddress());
    }

    static DocumentResponse toResponse(CustomerDocument d) {
        String downloadUrl = "/api/customers/%d/documents/%d/download".formatted(d.getCustomer().getId(), d.getId());
        return new DocumentResponse(d.getId(), d.getDocumentType(),
                StoredFileNames.fileNameOf(d.getStoredFileName()), d.getOriginalFileName(), d.getContentType(),
                d.getFileSize(), d.getRemarks(), d.getUploadedBy(), d.getCreatedAt(), downloadUrl);
    }

    static NoteResponse toResponse(CustomerNote n) {
        return new NoteResponse(n.getId(), n.getContent(), n.getCreatedBy(), n.getCreatedAt());
    }

    static ActivityResponse toResponse(CustomerActivity a) {
        return new ActivityResponse(a.getId(), a.getActivityType(), a.getDescription(), a.getOccurredAt(),
                a.getReferenceType(), a.getReferenceId());
    }

    /** Trims a value and turns blank strings into null so optional fields are stored consistently. */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
