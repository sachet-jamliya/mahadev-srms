package com.mahadev.srms.invoice.service;

import com.mahadev.srms.invoice.config.ShowroomProperties;
import com.mahadev.srms.invoice.dto.InvoiceCopy;
import com.mahadev.srms.invoice.entity.Invoice;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePdfRendererTest {

    private final InvoicePdfRenderer renderer = new InvoicePdfRenderer(
            new ShowroomProperties("Mahadev Electrical Vehicles", "Dewas", "", "", "23ABCDE1234F1Z5", "Madhya Pradesh", "23"));

    @Test
    void rtoCopyShowsTheGstSplitOfTheExShowroomPrice() throws IOException {
        String text = text(InvoiceCopy.RTO);
        assertThat(text).contains("VEHICLE PURCHASE BILL", "RTO COPY", "AVO/2369/20255805",
                "Taxable value of Ampere Nexus IoT", "1,14,190.48", "CGST @ 2.5%", "2,854.76", "SGST @ 2.5%",
                "Ex-showroom price (incl. GST 5%)", "Rs. 1,19,900.00", "One Lakh Nineteen Thousand Nine Hundred");
        assertThat(text).doesNotContain("On-road", "1,25,500", "TAX INVOICE");
    }

    @Test
    void customerCopyShowsOnlyTheOnRoadPrice() throws IOException {
        String text = text(InvoiceCopy.CUSTOMER);
        assertThat(text).contains("CUSTOMER COPY", "AVO/2369/20255805", "On-road price of Ampere Nexus IoT",
                "Rs. 1,25,500.00", "One Lakh Twenty Five Thousand Five Hundred");
        assertThat(text).doesNotContain("CGST", "Taxable", "1,19,900");
    }

    @Test
    void neitherCopyShowsTheRemovedFields() throws IOException {
        for (InvoiceCopy copy : InvoiceCopy.values()) {
            String text = text(copy);
            // The buyer's GSTIN, manufacture year, registration no. and HSN code are no longer printed.
            assertThat(text).doesNotContain("27AAAAA0000A1Z5", "Manufacture year", "Registration no.",
                    "MP09AB1234", "HSN");
        }
    }

    private String text(InvoiceCopy copy) throws IOException {
        byte[] pdf = renderer.render(invoice(), copy);
        try (PdfReader reader = new PdfReader(pdf)) {
            return new PdfTextExtractor(reader).getTextFromPage(1);
        }
    }

    private static Invoice invoice() {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber("MEV/2026-27/0007");
        inv.setInvoiceDate(LocalDate.of(2026, 12, 11));
        inv.setCustomerCode("CUST-0007");
        inv.setCustomerName("Test Buyer");
        inv.setCustomerMobile("9876500000");
        inv.setCustomerGstin("27AAAAA0000A1Z5");
        inv.setModelName("Ampere Nexus IoT");
        inv.setVehicleCategory("RTO");
        inv.setManufactureYear(2026);
        inv.setRegistrationNumber("MP09AB1234");
        inv.setChassisNumber("CHS0000001");
        inv.setMotorNumber("MTR0000001");
        inv.setInsurancePolicyNumber("AVO/2369/20255805");
        inv.setExShowroomPrice(new BigDecimal("119900.00"));
        inv.setGstRate(new BigDecimal("5.00"));
        inv.setTaxableValue(new BigDecimal("114190.48"));
        inv.setCgstAmount(new BigDecimal("2854.76"));
        inv.setSgstAmount(new BigDecimal("2854.76"));
        inv.setOnRoadPrice(new BigDecimal("125500.00"));
        inv.setGrandTotal(new BigDecimal("125500.00"));
        return inv;
    }
}
