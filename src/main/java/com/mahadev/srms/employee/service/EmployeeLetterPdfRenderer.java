package com.mahadev.srms.employee.service;

import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.invoice.config.ShowroomProperties;
import com.mahadev.srms.invoice.service.InvoiceMath;
import com.mahadev.srms.invoice.service.InvoicePdfRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.ListItem;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The joining (appointment) letter and the relieving letter of an employee, on the showroom letterhead (A4).
 * Each letter is dated on the joining or leaving day, so downloading it again gives the same letter. Letters use
 * the employee's name instead of he/she.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmployeeLetterPdfRenderer {

    private static final Color BRAND = new Color(5, 150, 105);
    private static final Color GREY = new Color(100, 116, 139);
    private static final Color LINE = new Color(203, 213, 225);
    private static final Font NAME = new Font(Font.HELVETICA, 16, Font.BOLD, BRAND);
    private static final Font TITLE = new Font(Font.HELVETICA, 13, Font.BOLD);
    private static final Font BOLD = new Font(Font.HELVETICA, 10.5f, Font.BOLD);
    private static final Font TEXT = new Font(Font.HELVETICA, 10.5f, Font.NORMAL);
    private static final Font SMALL = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, GREY);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH);
    private static final byte[] LOGO = loadLogo();

    private final ShowroomProperties showroom;

    public byte[] joiningLetter(Employee e) {
        String designation = e.getDesignation().label();
        return render("Joining letter " + e.getEmployeeCode(), doc -> {
            doc.add(meta("MEV/HR/" + e.getEmployeeCode() + "/JL", e.getJoiningDate()));
            doc.add(title("APPOINTMENT AND JOINING LETTER"));
            addressee(doc, e);
            doc.add(subject("Appointment as " + designation));
            doc.add(para("Dear " + e.getFullName() + ","));

            Paragraph offer = para(null);
            offer.add(new Chunk("We are pleased to appoint you as ", TEXT));
            offer.add(new Chunk(designation, BOLD));
            offer.add(new Chunk(" at " + showroom.name() + ", " + showroom.address() + ", with effect from ", TEXT));
            offer.add(new Chunk(e.getJoiningDate().format(DATE), BOLD));
            offer.add(new Chunk(". Your employee code is ", TEXT));
            offer.add(new Chunk(e.getEmployeeCode(), BOLD));
            offer.add(new Chunk(".", TEXT));
            doc.add(offer);

            if (e.getMonthlySalary() != null) {
                Paragraph salary = para(null);
                salary.add(new Chunk("Your monthly salary will be ", TEXT));
                salary.add(new Chunk("Rs. " + InvoicePdfRenderer.number(e.getMonthlySalary()), BOLD));
                salary.add(new Chunk(" (" + InvoiceMath.rupeesInWords(e.getMonthlySalary()) + ").", TEXT));
                doc.add(salary);
            }

            doc.add(para("The terms of your employment are:"));
            org.openpdf.text.List terms = new org.openpdf.text.List(org.openpdf.text.List.ORDERED);
            terms.setIndentationLeft(14);
            for (String term : List.of(
                    "You will carry out the duties of a " + designation + " and any other work given to you by the management.",
                    "You will follow the showroom's working hours, rules and instructions as issued from time to time.",
                    "You will keep customers' personal details and documents (such as Aadhaar and PAN cards) and the "
                            + "showroom's business information confidential, during and after your employment.",
                    "Either side may end this employment by giving notice as per the showroom's policy.")) {
                ListItem item = new ListItem(term, TEXT);
                item.setSpacingAfter(3);
                terms.add(item);
            }
            doc.add(terms);

            Paragraph closing = para("Please sign and return a copy of this letter as your acceptance. We welcome you to "
                    + showroom.name() + " and wish you a successful career with us.");
            closing.setSpacingBefore(8);
            doc.add(closing);
            doc.add(signatures("Accepted by " + e.getFullName() + "\nSignature and date"));
        });
    }

    public byte[] relievingLetter(Employee e) {
        LocalDate left = e.getLeavingDate();
        String name = e.getFullName();
        return render("Relieving letter " + e.getEmployeeCode(), doc -> {
            doc.add(meta("MEV/HR/" + e.getEmployeeCode() + "/RL", left));
            doc.add(title("RELIEVING LETTER"));
            addressee(doc, e);
            doc.add(subject("Relieving from employment"));
            doc.add(para("Dear " + name + ","));

            Paragraph certify = para(null);
            certify.add(new Chunk("This is to certify that ", TEXT));
            certify.add(new Chunk(name, BOLD));
            String relation = EmployeeService.relationLabel(e);
            if (relation != null) {
                certify.add(new Chunk(" (" + relation + " " + e.getRelativeName() + ")", TEXT));
            }
            certify.add(new Chunk(", employee code " + e.getEmployeeCode() + ", worked with " + showroom.name()
                    + " as ", TEXT));
            certify.add(new Chunk(e.getDesignation().label(), BOLD));
            certify.add(new Chunk(" from ", TEXT));
            certify.add(new Chunk(e.getJoiningDate().format(DATE), BOLD));
            certify.add(new Chunk(" to ", TEXT));
            certify.add(new Chunk(left.format(DATE), BOLD));
            certify.add(new Chunk(".", TEXT));
            doc.add(certify);

            doc.add(para(name + " has been relieved from duties with effect from the close of working hours on "
                    + left.format(DATE) + "."));
            doc.add(para("We thank " + name + " for the services given to the showroom and wish " + name
                    + " every success in the future."));
            doc.add(signatures(null));
        });
    }

    private interface Body {
        void write(Document doc);
    }

    private byte[] render(String title, Body body) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 54, 54, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.addTitle(title);
        doc.addAuthor(showroom.name());
        doc.open();
        doc.add(letterhead());
        body.write(doc);
        Paragraph footer = new Paragraph("This is a computer-generated letter.", SMALL);
        footer.setSpacingBefore(24);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);
        doc.close();
        byte[] pdf = out.toByteArray();
        log.debug("Rendered {}: {} bytes", title, pdf.length);
        return pdf;
    }

    private PdfPTable letterhead() {
        PdfPTable t = new PdfPTable(new float[]{15, 85});
        t.setWidthPercentage(100);
        PdfPCell logo = cell();
        logo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        logo.addElement(logo());
        t.addCell(logo);
        PdfPCell seller = cell();
        seller.setVerticalAlignment(Element.ALIGN_MIDDLE);
        seller.addElement(new Paragraph(showroom.name(), NAME));
        seller.addElement(new Paragraph(showroom.address(), SMALL));
        List<String> contact = new ArrayList<>();
        if (!showroom.phone().isBlank()) {
            contact.add("Phone: " + showroom.phone());
        }
        if (!showroom.email().isBlank()) {
            contact.add("Email: " + showroom.email());
        }
        if (!contact.isEmpty()) {
            seller.addElement(new Paragraph(String.join("  |  ", contact), SMALL));
        }
        t.addCell(seller);
        PdfPCell rule = cell();
        rule.setColspan(2);
        rule.setBorder(Rectangle.BOTTOM);
        rule.setBorderColor(LINE);
        rule.setFixedHeight(8);
        t.addCell(rule);
        t.setSpacingAfter(14);
        return t;
    }

    private static PdfPTable meta(String reference, LocalDate date) {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        PdfPCell ref = cell();
        ref.addElement(new Phrase("Ref: " + reference, TEXT));
        PdfPCell dated = cell();
        Paragraph d = new Paragraph("Date: " + date.format(DATE), TEXT);
        d.setAlignment(Element.ALIGN_RIGHT);
        dated.addElement(d);
        t.addCell(ref);
        t.addCell(dated);
        return t;
    }

    private static Paragraph title(String text) {
        Paragraph p = new Paragraph(text, TITLE);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(14);
        p.setSpacingAfter(12);
        return p;
    }

    private static void addressee(Document doc, Employee e) {
        doc.add(new Paragraph("To,", TEXT));
        doc.add(new Paragraph(e.getFullName(), BOLD));
        String relation = EmployeeService.relationLabel(e);
        if (relation != null) {
            doc.add(new Paragraph(relation + " " + e.getRelativeName(), TEXT));
        }
        for (String line : new String[]{e.getAddressLine1(), e.getAddressLine2()}) {
            if (line != null) {
                doc.add(new Paragraph(line, TEXT));
            }
        }
        String place = String.join(", ", nonNull(e.getCity(), e.getState()));
        if (!place.isEmpty() || e.getPinCode() != null) {
            doc.add(new Paragraph(place + (e.getPinCode() == null ? "" : (place.isEmpty() ? "" : " - ") + e.getPinCode()), TEXT));
        }
        doc.add(new Paragraph("Mobile: " + e.getPrimaryMobile(), TEXT));
    }

    private static Paragraph subject(String text) {
        Paragraph p = new Paragraph();
        p.add(new Chunk("Subject: ", BOLD));
        p.add(new Chunk(text, BOLD));
        p.setSpacingBefore(12);
        p.setSpacingAfter(8);
        return p;
    }

    private static Paragraph para(String text) {
        Paragraph p = text == null ? new Paragraph() : new Paragraph(text, TEXT);
        p.setLeading(15);
        p.setSpacingAfter(8);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        return p;
    }

    /** Showroom signatory on the right; with {@code employeeLine}, the employee's acceptance on the left. */
    private PdfPTable signatures(String employeeLine) {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.setSpacingBefore(48);
        PdfPCell employee = cell();
        if (employeeLine != null) {
            employee.setBorder(Rectangle.TOP);
            employee.setBorderColor(LINE);
            employee.setPhrase(new Phrase(employeeLine, TEXT));
            employee.setPaddingTop(4);
        }
        PdfPCell seller = cell();
        seller.setBorder(Rectangle.TOP);
        seller.setBorderColor(LINE);
        seller.setPaddingTop(4);
        seller.setPhrase(new Phrase("For " + showroom.name() + "\nAuthorised signatory", TEXT));
        seller.setHorizontalAlignment(Element.ALIGN_RIGHT);
        employee.setPaddingRight(24);
        seller.setPaddingLeft(24);
        t.addCell(employee);
        t.addCell(seller);
        return t;
    }

    private static List<String> nonNull(String... values) {
        List<String> list = new ArrayList<>();
        for (String v : values) {
            if (v != null) {
                list.add(v);
            }
        }
        return list;
    }

    private static PdfPCell cell() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(2);
        return c;
    }

    private static Image logo() {
        try {
            Image image = Image.getInstance(LOGO);
            image.scaleToFit(64, 40);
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
}
