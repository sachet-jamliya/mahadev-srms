package com.mahadev.srms.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Mobile numbers in error messages are masked before they reach the log. */
class LogMaskingTest {

    @Test
    void masksTenDigitMobileNumbers() {
        assertThat(GlobalExceptionHandler.masked("A customer with mobile 9876543210 already exists"))
                .isEqualTo("A customer with mobile 98******10 already exists");
        assertThat(GlobalExceptionHandler.masked("Customer with mobile not found: 9000011122"))
                .isEqualTo("Customer with mobile not found: 90******22");
    }

    @Test
    void leavesOtherNumbersAlone() {
        assertThat(GlobalExceptionHandler.masked("Job SRV/2026-27/0001 is open")).isEqualTo("Job SRV/2026-27/0001 is open");
        assertThat(GlobalExceptionHandler.masked("Chassis number MCFG45634DC66574 is already registered"))
                .isEqualTo("Chassis number MCFG45634DC66574 is already registered");
        assertThat(GlobalExceptionHandler.masked(null)).isNull();
    }
}
