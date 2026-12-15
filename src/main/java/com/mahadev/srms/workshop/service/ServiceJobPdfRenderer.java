package com.mahadev.srms.workshop.service;

import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.invoice.config.ShowroomProperties;
import com.mahadev.srms.invoice.service.InvoicePdfRenderer;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.workshop.entity.ServiceJob;
import com.mahadev.srms.workshop.entity.ServiceJobPart;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The two A4 printouts of a service job, in the same look as the purchase bill: the job card (receipt for the
 * scooter when it comes in, no prices) and the service bill (work done, labour, parts and total). No GST on service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceJobPdfRenderer {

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
    private static final byte[] LOGO = loadLogo();

    private final ShowroomProperties showroom;

    /** Job card, given when the scooter comes in: who, which scooter, and the complaints. No prices. */
    public byte[] jobCard(ServiceJob job) {
        return document("Service job card " + job.getJobNumber(), doc -> {
            doc.add(header(job, false));
            doc.add(customer(job));
            doc.add(section("Scooter"));
            doc.add(scooter(job));
            doc.add(section("Customer's complaints"));
            doc.add(box(job.getComplaints(), 0));
            doc.add(signatures());
            doc.add(footer("Charges for labour and parts are given on the service bill at delivery."));
        });
    }

    /** Service bill, given at delivery: the work done, labour, each part and the total. No GST. */
    public byte[] bill(ServiceJob job) {
        return document("Service bill " + job.getJobNumber(), doc -> {
            doc.add(header(job, true));
            doc.add(customer(job));
            doc.add(section("Scooter"));
            doc.add(scooter(job));
            doc.add(section("Customer's complaints"));
            doc.add(box(job.getComplaints(), 0));
            doc.add(section("Work done"));
            doc.add(box(job.getWorkDone() == null ? "—" : job.getWorkDone(), 0));
            doc.add(section("Charges"));
            doc.add(charges(job));
            doc.add(signatures());
            doc.add(footer("No GST is charged on service. Parts marked \"Warranty\" are replaced free of cost."));
        });
    }

    private interface Body {
        void write(Document doc);
    }

    private byte[] document(String title, Body body) {
        long started = System.nanoTime();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 32, 32);
        PdfWriter.getInstance(doc, out);
        doc.addTitle(title);
        doc.addAuthor(showroom.name());
        doc.open();
        body.write(doc);
        doc.close();
        byte[] pdf = out.toByteArray();
        log.debug("Rendered PDF '{}': {} bytes in {} ms", title, pdf.length, (System.nanoTime() - started) / 1_000_000);
        return pdf;
    }

    private static Paragraph footer(String text) {
        Paragraph footer = new Paragraph(text, SMALL);
        footer.setSpacingBefore(10);
        footer.setAlignment(Element.ALIGN_CENTER);
        return footer;
    }

    private PdfPTable header(ServiceJob job, boolean bill) {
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
        if (!showroom.phone().isBlank()) {
            seller.addElement(new Paragraph("Phone: " + showroom.phone(), TEXT));
        }
        t.addCell(seller);

        PdfPCell meta = cell();
        Paragraph title = new Paragraph(bill ? "SERVICE BILL" : "SERVICE JOB CARD", new Font(Font.HELVETICA, 13, Font.BOLD));
        title.setAlignment(Element.ALIGN_RIGHT);
        meta.addElement(title);
        Paragraph type = new Paragraph(ServiceJobService.typeLabel(job).toUpperCase(Locale.ROOT),
                new Font(Font.HELVETICA, 9, Font.BOLD, BRAND));
        type.setAlignment(Element.ALIGN_RIGHT);
        type.setSpacingAfter(2);
        meta.addElement(type);
        meta.addElement(right("Job no: ", job.getJobNumber()));
        meta.addElement(right("Date in: ", job.getDateIn().format(DATE)));
        if (!bill && job.getPromisedDate() != null) {
            meta.addElement(right("Promised by: ", job.getPromisedDate().format(DATE)));
        }
        if (bill) {
            // Delivered jobs carry their delivery date; a bill printed when ready is dated today.
            LocalDate billDate = job.getDeliveredAt() == null ? LocalDate.now(ServiceJobService.SHOWROOM_TIME)
                    : LocalDate.ofInstant(job.getDeliveredAt(), ServiceJobService.SHOWROOM_TIME);
            meta.addElement(right("Bill date: ", billDate.format(DATE)));
        }
        if (job.getStatus() == ServiceJob.Status.CANCELLED) {
            Paragraph c = new Paragraph("CANCELLED" + (job.getCancelReason() == null ? "" : ": " + job.getCancelReason()),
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

    private PdfPTable customer(ServiceJob job) {
        Customer c = job.getCustomer();
        PdfPTable t = table(new float[]{60, 40});
        t.setSpacingBefore(8);
        PdfPCell owner = boxed();
        owner.addElement(new Paragraph("CUSTOMER", HEADING));
        owner.addElement(new Paragraph(c.getFullName(), BIG_BOLD));
        owner.addElement(new Paragraph("Mobile: " + c.getPrimaryMobile() + "  |  Customer code: " + c.getCustomerCode(), TEXT));
        t.addCell(owner);

        PdfPCell mechanic = boxed();
        mechanic.addElement(new Paragraph("MECHANIC", HEADING));
        mechanic.addElement(new Paragraph(job.getMechanicName() == null ? "—" : job.getMechanicName(), BOLD));
        mechanic.addElement(new Paragraph(" ", SMALL));
        mechanic.addElement(new Paragraph("ODOMETER", HEADING));
        mechanic.addElement(new Paragraph(job.getOdometerKm() == null ? "—" : job.getOdometerKm() + " km", BOLD));
        t.addCell(mechanic);
        return t;
    }

    private PdfPTable scooter(ServiceJob job) {
        CustomerVehicle v = job.getVehicle();
        PdfPTable t = table(new float[]{18, 32, 18, 32});
        pair(t, "Model", v.getModelName(), "Colour", v.getColor());
        pair(t, "Chassis no. (VIN)", v.getChassisNumber(), "Motor no.", v.getMotorNumber());
        pair(t, "Registration no.", v.getRegistrationNumber(), "Sold by",
                v.soldByMahadevEv() ? showroom.name() : "Outside (bought elsewhere)");
        pair(t, "Purchase date", v.getPurchaseDate() == null ? null : v.getPurchaseDate().format(DATE), "Battery no.",
                v.getBatteryNumber());
        pair(t, "Motor warranty", warranty(v.getVehicleWarrantyUntil(), job.getDateIn()), "Battery warranty",
                warranty(v.getBatteryWarrantyUntil(), job.getDateIn()));
        return t;
    }

    /** Labour, then each part, then the total payable. Columns: #, description, qty, rate, amount. */
    private PdfPTable charges(ServiceJob job) {
        PdfPTable t = table(new float[]{6, 52, 10, 15, 17});
        String[] heads = {"#", "DESCRIPTION", "QTY", "RATE", "AMOUNT (RS.)"};
        for (int i = 0; i < heads.length; i++) {
            PdfPCell c = cell(new Phrase(heads[i], HEADING));
            c.setBackgroundColor(SHADE);
            if (i >= 2) {
                c.setHorizontalAlignment(Element.ALIGN_RIGHT);
            }
            t.addCell(c);
        }
        String labour = job.getType() == ServiceJob.Type.FREE_SERVICE
                ? "Labour charge (free service " + job.getFreeServiceNumber() + ")"
                : "Labour charge";
        line(t, "1", labour, "", "", job.getLabourCharge() == null ? "To be decided" : InvoicePdfRenderer.number(job.getLabourCharge()));
        int n = 2;
        for (ServiceJobPart p : job.getParts()) {
            String name = p.getName() + (p.getPartNumber() == null ? "" : " (" + p.getPartNumber() + ")");
            line(t, String.valueOf(n++), name, String.valueOf(p.getQuantity()), InvoicePdfRenderer.number(p.getUnitPrice()),
                    p.isUnderWarranty() ? "Warranty  0.00" : InvoicePdfRenderer.number(p.getAmount()));
        }
        if (job.getParts().isEmpty()) {
            PdfPCell none = cell(new Phrase("No parts fitted", SMALL));
            none.setColspan(5);
            none.setBorder(Rectangle.BOTTOM);
            none.setBorderColor(LINE);
            t.addCell(none);
        }
        if (!job.getParts().isEmpty()) {
            total(t, "Parts total", InvoicePdfRenderer.number(job.partsTotal()), TEXT);
        }
        total(t, job.getStatus() == ServiceJob.Status.DELIVERED ? "Total paid" : "Total payable",
                "Rs. " + InvoicePdfRenderer.number(job.totalAmount()), BIG_BOLD);
        return t;
    }

    private static void line(PdfPTable t, String no, String description, String qty, String rate, String amount) {
        String[] values = {no, description, qty, rate, amount};
        for (int i = 0; i < values.length; i++) {
            PdfPCell c = cell(new Phrase(values[i], i == 4 ? BOLD : TEXT));
            c.setBorder(Rectangle.BOTTOM);
            c.setBorderColor(LINE);
            if (i >= 2) {
                c.setHorizontalAlignment(Element.ALIGN_RIGHT);
            }
            t.addCell(c);
        }
    }

    private static void total(PdfPTable t, String label, String amount, Font font) {
        PdfPCell l = cell(new Phrase(label, font));
        l.setColspan(4);
        l.setHorizontalAlignment(Element.ALIGN_RIGHT);
        PdfPCell a = cell(new Phrase(amount, font));
        a.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(l);
        t.addCell(a);
    }

    private PdfPTable signatures() {
        PdfPTable t = table(new float[]{50, 50});
        t.setSpacingBefore(36);
        PdfPCell customer = cell(new Phrase("Customer's signature", TEXT));
        customer.setBorder(Rectangle.TOP);
        customer.setBorderColor(LINE);
        PdfPCell advisor = cell(new Phrase("For " + showroom.name() + "\nService advisor", TEXT));
        advisor.setBorder(Rectangle.TOP);
        advisor.setBorderColor(LINE);
        advisor.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(customer);
        t.addCell(advisor);
        return t;
    }

    // ---- helpers ----

    private static String warranty(LocalDate until, LocalDate on) {
        if (until == null) {
            return null;
        }
        return (until.isBefore(on) ? "Expired " : "Valid till ") + until.format(DATE);
    }

    /** Text in a bordered box; with minHeight, an empty box for the mechanic to write in. */
    private static PdfPTable box(String text, float minHeight) {
        PdfPTable t = table(new float[]{100});
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, TEXT));
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(LINE);
        c.setPadding(6);
        if (minHeight > 0) {
            c.setMinimumHeight(minHeight);
        }
        t.addCell(c);
        return t;
    }

    private static Image logoImage() {
        try {
            Image image = Image.getInstance(LOGO);
            image.scaleToFit(72, 46);
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] loadLogo() {
        try (InputStream in = new ClassPathResource("invoice/ampere-logo.png").getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("invoice/ampere-logo.png is missing from the classpath", e);
        }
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

    private static Paragraph right(String label, String value) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, TEXT));
        p.add(new Chunk(value, BOLD));
        p.setAlignment(Element.ALIGN_RIGHT);
        return p;
    }
}
