package com.mahadev.srms.employee.entity;

import com.mahadev.srms.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * An employee's photo or KYC card image (JPEG/PNG). One of each type per employee; uploading again replaces it.
 * The file lives in document storage under a name such as "EMP-0001/EMP-0001_Ravi-Kumar_Aadhaar-Front_20261218-101500.jpg".
 */
@Entity
@Table(name = "employee_documents")
@Getter
@Setter
@NoArgsConstructor
public class EmployeeDocument extends BaseEntity {

    public enum Type {
        PHOTO, AADHAAR_FRONT, AADHAAR_BACK, PAN_FRONT;

        /** "Aadhaar card (front)" */
        public String displayName() {
            return switch (this) {
                case PHOTO -> "Photo";
                case AADHAAR_FRONT -> "Aadhaar card (front)";
                case AADHAAR_BACK -> "Aadhaar card (back)";
                case PAN_FRONT -> "PAN card";
            };
        }

        /** The document part of the stored file name, e.g. "Aadhaar-Front". */
        public String fileLabel() {
            return switch (this) {
                case PHOTO -> "Photo";
                case AADHAAR_FRONT -> "Aadhaar-Front";
                case AADHAAR_BACK -> "Aadhaar-Back";
                case PAN_FRONT -> "PAN-Card";
            };
        }
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Type documentType;

    @Column(nullable = false, length = 255)
    private String originalFileName;

    @Column(nullable = false, unique = true, length = 100)
    private String storedFileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private long fileSize;
}
