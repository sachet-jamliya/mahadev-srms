package com.mahadev.srms.invoice.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceMathTest {

    @Test
    void splitsGstInclusivePrice() {
        assertEquals(new BigDecimal("114190.48"), InvoiceMath.taxableValue(new BigDecimal("119900.00"), new BigDecimal("5")));
        assertEquals(new BigDecimal("100000.00"), InvoiceMath.taxableValue(new BigDecimal("118000.00"), new BigDecimal("18")));
    }

    @Test
    void financialYearStartsInApril() {
        assertEquals("2026-27", InvoiceMath.financialYear(LocalDate.of(2026, 12, 1)));
        assertEquals("2026-27", InvoiceMath.financialYear(LocalDate.of(2027, 3, 31)));
        assertEquals("2027-28", InvoiceMath.financialYear(LocalDate.of(2027, 4, 1)));
        assertEquals("2099-00", InvoiceMath.financialYear(LocalDate.of(2099, 4, 1)));
    }

    @Test
    void writesRupeesInIndianWords() {
        assertEquals("Rupees One Lakh Twenty Five Thousand Five Hundred Only",
                InvoiceMath.rupeesInWords(new BigDecimal("125500")));
        assertEquals("Rupees Twelve Crore Thirty Four Lakh Fifty Six Thousand Seven Hundred Eighty Nine and Fifty Paise Only",
                InvoiceMath.rupeesInWords(new BigDecimal("123456789.50")));
        assertEquals("Rupees Zero Only", InvoiceMath.rupeesInWords(BigDecimal.ZERO));
        assertEquals("Rupees Ninety Nine Thousand Only", InvoiceMath.rupeesInWords(new BigDecimal("99000")));
    }

    @Test
    void groupsDigitsTheIndianWay() {
        assertEquals("1,19,900.00", InvoicePdfRenderer.number(new BigDecimal("119900")));
        assertEquals("1,23,45,678.90", InvoicePdfRenderer.number(new BigDecimal("12345678.9")));
    }
}
