package com.mahadev.srms.invoice.service;

import com.mahadev.srms.invoice.config.ShowroomProperties;
import com.mahadev.srms.invoice.dto.InvoiceCopy;
import com.mahadev.srms.invoice.entity.Invoice;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfGState;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Draws an A4 vehicle purchase bill in one of two copies: the RTO copy shows the ex-showroom price (incl. GST), the
 * customer copy the on-road price. The built-in PDF fonts have no ₹ sign, so amounts are printed as "Rs.".
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InvoicePdfRenderer {

    private static final Color BRAND = new Color(5, 150, 105);
    private static final Color GREY = new Color(100, 116, 139);
    private static final Color LINE = new Color(203, 213, 225);
    private static final Color SHADE = new Color(241, 245, 249);
    private static final Font TITLE = new Font(Font.HELVETICA, 16, Font.BOLD, BRAND);
    private static final Font HEADING = new Font(Font.HELVETICA, 9, Font.BOLD, GREY);
    private static final Font BOLD = new Font(Font.HELVETICA, 9, Font.BOLD);
    private static final Font BIG_BOLD = new Font(Font.HELVETICA, 11, Font.BOLD);
    private static final Font TEXT = new Font(Font.HELVETICA, 9, Font.NORMAL);
    private static final Font SMALL = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, GREY);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    /** Brand logo printed at the top left of every invoice. */
    private static final byte[] LOGO = loadLogo();

    private final ShowroomProperties showroom;

    public byte[] render(Invoice inv, InvoiceCopy copy) {
        long started = System.nanoTime();
        log.debug("Rendering {} copy of invoice {} (id {}), status {}", copy, inv.getInvoiceNumber(), inv.getId(),
                inv.getStatus());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 32, 32);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        doc.addTitle("Vehicle purchase bill " + inv.getInvoiceNumber() + " (" + copy.label() + ")");
        doc.addAuthor(showroom.name());
        doc.open();
        if (inv.getStatus() == InvoiceStatus.CANCELLED) {
            watermark(writer.getDirectContentUnder(), "CANCELLED");
        }

        doc.add(header(inv, copy));
        doc.add(billTo(inv));
        doc.add(section("Vehicle details"));
        doc.add(vehicle(inv));
        doc.add(section("Amount"));
        BigDecimal price = copy == InvoiceCopy.RTO ? inv.getExShowroomPrice() : inv.customerPrice();
        doc.add(amount(inv, copy, price));
        Paragraph words = new Paragraph(InvoiceMath.rupeesInWords(price), BOLD);
        words.setSpacingBefore(4);
        doc.add(words);
        doc.add(extras(inv));
        doc.add(signatures());
        Paragraph footer = new Paragraph(copy == InvoiceCopy.RTO
                ? "This is a computer-generated bill. The ex-showroom price is inclusive of GST."
                : "This is a computer-generated bill. The on-road price is the total amount payable for the vehicle.", SMALL);
        footer.setSpacingBefore(10);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);
        doc.close();
        byte[] pdf = out.toByteArray();
        log.debug("Rendered {} copy of invoice {}: {} bytes in {} ms", copy, inv.getInvoiceNumber(), pdf.length,
                (System.nanoTime() - started) / 1_000_000);
        return pdf;
    }

    private PdfPTable header(Invoice inv, InvoiceCopy copy) {
        PdfPTable t = table(new float[]{15, 49, 36});
        PdfPCell logo = cell();
        logo.setPaddingRight(8);
        logo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        logo.addElement(logoImage());
        t.addCell(logo);

        PdfPCell seller = cell();
        seller.setVerticalAlignment(Element.ALIGN_MIDDLE);
        seller.addElement(new Paragraph(showroom.name(), TITLE));
        seller.addElement(new Paragraph(showroom.address(), TEXT));
        String contact = join("  |  ", blankToNull(showroom.phone()) == null ? null : "Phone: " + showroom.phone(),
                blankToNull(showroom.email()) == null ? null : "Email: " + showroom.email());
        if (contact != null) {
            seller.addElement(new Paragraph(contact, TEXT));
        }
        seller.addElement(new Paragraph(join("  |  ",
                blankToNull(showroom.gstin()) == null ? "GSTIN: not set" : "GSTIN: " + showroom.gstin(),
                "State: " + showroom.state() + " (" + showroom.stateCode() + ")"), BOLD));
        t.addCell(seller);

        PdfPCell meta = cell();
        Paragraph title = new Paragraph("VEHICLE PURCHASE BILL", new Font(Font.HELVETICA, 13, Font.BOLD));
        title.setAlignment(Element.ALIGN_RIGHT);
        meta.addElement(title);
        Paragraph copyLabel = new Paragraph(copy.label().toUpperCase(Locale.ROOT), new Font(Font.HELVETICA, 9, Font.BOLD, BRAND));
        copyLabel.setAlignment(Element.ALIGN_RIGHT);
        copyLabel.setSpacingAfter(2);
        meta.addElement(copyLabel);
        meta.addElement(right("Invoice no: ", inv.getInvoiceNumber()));
        meta.addElement(right("Date: ", inv.getInvoiceDate().format(DATE)));
        meta.addElement(right("Customer code: ", inv.getCustomerCode()));
        if (inv.getStatus() == InvoiceStatus.CANCELLED) {
            Paragraph c = new Paragraph("CANCELLED" + (inv.getCancelReason() == null ? "" : ": " + inv.getCancelReason()),
                    new Font(Font.HELVETICA, 9, Font.BOLD, new Color(220, 38, 38)));
            c.setAlignment(Element.ALIGN_RIGHT);
            meta.addElement(c);
        }
        t.addCell(meta);

        PdfPCell rule = cell();
        rule.setColspan(3);
        rule.setBorder(Rectangle.BOTTOM);
        rule.setBorderColor(BRAND);
        rule.setBorderWidthBottom(1.5f);
        rule.setFixedHeight(6);
        t.addCell(rule);
        return t;
    }

    private PdfPTable billTo(Invoice inv) {
        PdfPTable t = table(new float[]{60, 40});
        t.setSpacingBefore(8);
        PdfPCell buyer = boxed();
        buyer.addElement(new Paragraph("BILL TO", HEADING));
        buyer.addElement(new Paragraph(inv.getCustomerName(), BIG_BOLD));
        if (inv.getBusinessName() != null) {
            buyer.addElement(new Paragraph(inv.getBusinessName(), BOLD));
        }
        if (inv.getRelativeName() != null) {
            buyer.addElement(new Paragraph(inv.getRelationLabel() + " " + inv.getRelativeName(), TEXT));
        }
        buyer.addElement(new Paragraph(inv.getBillingAddress() == null ? "Address not recorded" : inv.getBillingAddress(), TEXT));
        buyer.addElement(new Paragraph(join("  |  ", "Mobile: " + inv.getCustomerMobile(),
                inv.getCustomerEmail() == null ? null : "Email: " + inv.getCustomerEmail()), TEXT));
        t.addCell(buyer);

        PdfPCell supply = boxed();
        supply.addElement(new Paragraph("PLACE OF SUPPLY", HEADING));
        supply.addElement(new Paragraph(showroom.state() + " (" + showroom.stateCode() + ")", BOLD));
        supply.addElement(new Paragraph(" ", SMALL));
        supply.addElement(new Paragraph("PAYMENT MODE", HEADING));
        supply.addElement(new Paragraph(inv.getPaymentMode() == null ? "—" : inv.getPaymentMode(), BOLD));
        t.addCell(supply);
        return t;
    }

    private PdfPTable vehicle(Invoice inv) {
        PdfPTable t = table(new float[]{18, 32, 18, 32});
        pair(t, "Model", inv.getModelName(), "Colour", inv.getColor());
        pair(t, "Category", "NON_RTO".equals(inv.getVehicleCategory()) ? "Non-RTO" : "RTO", "Motor power",
                inv.getMotorPowerWatts() == null ? null : inv.getMotorPowerWatts() + " W");
        pair(t, "Chassis no. (VIN)", inv.getChassisNumber(), "Motor no.", inv.getMotorNumber());
        pair(t, "Battery no.", inv.getBatteryNumber(), "Charger no.", inv.getChargerNumber());
        pair(t, "Battery", inv.getBatteryDescription(), "Insurance policy no.", inv.policyNumber());
        return t;
    }

    /**
     * RTO copy: the GST split (taxable value, CGST, SGST) adding up to the ex-showroom price.
     * Customer copy: the on-road price only.
     */
    private PdfPTable amount(Invoice inv, InvoiceCopy copy, BigDecimal price) {
        PdfPTable t = table(new float[]{70, 30});
        amountHeader(t);
        String label;
        if (copy == InvoiceCopy.RTO) {
            String rate = inv.getGstRate().stripTrailingZeros().toPlainString();
            String half = inv.getGstRate().divide(BigDecimal.valueOf(2)).stripTrailingZeros().toPlainString();
            amountRow(t, "Taxable value of " + inv.getModelName(), inv.getTaxableValue(), TEXT);
            amountRow(t, "CGST @ " + half + "%", inv.getCgstAmount(), TEXT);
            amountRow(t, "SGST @ " + half + "%", inv.getSgstAmount(), TEXT);
            label = "Ex-showroom price (incl. GST " + rate + "%)";
        } else {
            label = "On-road price of " + inv.getModelName();
        }
        PdfPCell l = cell(new Phrase(label, BIG_BOLD));
        l.setBackgroundColor(SHADE);
        l.setPadding(6);
        PdfPCell v = cell(new Phrase(rupees(price), BIG_BOLD));
        v.setBackgroundColor(SHADE);
        v.setPadding(6);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(l);
        t.addCell(v);
        return t;
    }

    private PdfPTable extras(Invoice inv) {
        PdfPTable t = table(new float[]{50, 50});
        t.setSpacingBefore(10);
        PdfPCell warranty = boxed();
        warranty.addElement(new Paragraph("WARRANTY", HEADING));
        warranty.addElement(new Paragraph("Battery: " + until(inv.getBatteryWarrantyUntil()), TEXT));
        warranty.addElement(new Paragraph("Motor: " + until(inv.getVehicleWarrantyUntil()), TEXT));
        t.addCell(warranty);
        PdfPCell remarks = boxed();
        remarks.addElement(new Paragraph("REMARKS", HEADING));
        remarks.addElement(new Paragraph(inv.getRemarks() == null ? "—" : inv.getRemarks(), TEXT));
        t.addCell(remarks);
        return t;
    }

    private PdfPTable signatures() {
        PdfPTable t = table(new float[]{50, 50});
        t.setSpacingBefore(36);
        PdfPCell customer = cell(new Phrase("Customer's signature", TEXT));
        customer.setBorder(Rectangle.TOP);
        customer.setBorderColor(LINE);
        PdfPCell seller = cell(new Phrase("For " + showroom.name() + "\nAuthorised signatory", TEXT));
        seller.setBorder(Rectangle.TOP);
        seller.setBorderColor(LINE);
        seller.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(customer);
        t.addCell(seller);
        return t;
    }

    // ---- helpers ----

    private static Image logoImage() {
        try {
            Image image = Image.getInstance(LOGO);
            image.scaleToFit(72, 46);
            return image;
        } catch (IOException e) {
            log.error("Could not load the invoice logo image", e);
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] loadLogo() {
        try (InputStream in = new ClassPathResource("invoice/ampere-logo.png").getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            log.error("Could not read invoice/ampere-logo.png from the classpath", e);
            throw new UncheckedIOException("invoice/ampere-logo.png is missing from the classpath", e);
        }
    }

    private static void watermark(PdfContentByte under, String text) {
        under.saveState();
        PdfGState state = new PdfGState();
        state.setFillOpacity(0.12f);
        under.setGState(state);
        ColumnText.showTextAligned(under, Element.ALIGN_CENTER,
                new Phrase(text, new Font(Font.HELVETICA, 96, Font.BOLD, new Color(220, 38, 38))),
                PageSize.A4.getWidth() / 2, PageSize.A4.getHeight() / 2, 45);
        under.restoreState();
    }

    private static Paragraph section(String title) {
        Paragraph p = new Paragraph(title.toUpperCase(Locale.ROOT), HEADING);
        p.setSpacingBefore(10);
        p.setSpacingAfter(4);
        return p;
    }

    private static PdfPTable table(float[] widths) {
        PdfPTable t = new PdfPTable(widths.length);
        t.setWidthPercentage(100);
        t.setWidths(widths);
        return t;
    }

    private static PdfPCell cell() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(2);
        return c;
    }

    private static PdfPCell cell(Phrase phrase) {
        PdfPCell c = new PdfPCell(phrase);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(4);
        return c;
    }

    private static PdfPCell boxed() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(LINE);
        c.setPadding(6);
        return c;
    }

    private static void pair(PdfPTable t, String label1, String value1, String label2, String value2) {
        for (String[] kv : new String[][]{{label1, value1}, {label2, value2}}) {
            PdfPCell l = cell(new Phrase(kv[0], SMALL));
            l.setBorder(Rectangle.BOTTOM);
            l.setBorderColor(LINE);
            PdfPCell v = cell(new Phrase(kv[1] == null || kv[1].isBlank() ? "—" : kv[1], BOLD));
            v.setBorder(Rectangle.BOTTOM);
            v.setBorderColor(LINE);
            t.addCell(l);
            t.addCell(v);
        }
    }

    private static void amountHeader(PdfPTable t) {
        for (String h : new String[]{"DESCRIPTION", "AMOUNT (RS.)"}) {
            PdfPCell c = cell(new Phrase(h, HEADING));
            c.setBackgroundColor(SHADE);
            if (h.startsWith("AMOUNT")) {
                c.setHorizontalAlignment(Element.ALIGN_RIGHT);
            }
            t.addCell(c);
        }
    }

    private static void amountRow(PdfPTable t, String label, BigDecimal amount, Font font) {
        PdfPCell l = cell(new Phrase(label, font));
        l.setBorder(Rectangle.BOTTOM);
        l.setBorderColor(LINE);
        PdfPCell v = cell(new Phrase(number(amount), font));
        v.setBorder(Rectangle.BOTTOM);
        v.setBorderColor(LINE);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(l);
        t.addCell(v);
    }

    private static Paragraph right(String label, String value) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, TEXT));
        p.add(new Chunk(value, BOLD));
        p.setAlignment(Element.ALIGN_RIGHT);
        return p;
    }

    private static String until(LocalDate date) {
        return date == null ? "—" : "valid till " + date.format(DATE);
    }

    /** Indian grouping, e.g. 119900 -> "1,19,900.00" (the JDK's en-IN format groups in thousands). */
    public static String number(BigDecimal amount) {
        BigDecimal value = InvoiceMath.money(amount);
        String sign = value.signum() < 0 ? "-" : "";
        String[] parts = value.abs().toPlainString().split("\\.");
        String digits = parts[0];
        StringBuilder grouped = new StringBuilder();
        if (digits.length() > 3) {
            String head = digits.substring(0, digits.length() - 3);
            for (int i = 0; i < head.length(); i++) {
                if (i > 0 && (head.length() - i) % 2 == 0) {
                    grouped.append(',');
                }
                grouped.append(head.charAt(i));
            }
            grouped.append(',').append(digits.substring(digits.length() - 3));
        } else {
            grouped.append(digits);
        }
        return sign + grouped + "." + parts[1];
    }

    private static String rupees(BigDecimal amount) {
        return "Rs. " + number(amount);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String join(String separator, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part != null) {
                if (!sb.isEmpty()) {
                    sb.append(separator);
                }
                sb.append(part);
            }
        }
        return sb.isEmpty() ? null : sb.toString();
    }
}
