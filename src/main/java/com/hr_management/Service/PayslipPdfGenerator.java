package com.hr_management.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.hr_management.Entity.Employee;
import com.hr_management.Entity.Payslip;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

@Component
public class PayslipPdfGenerator {

    private static final Color BORDER = new Color(200, 200, 200);
    private static final Color HEADER_BG = new Color(236, 240, 244);

    public byte[] generate(Payslip p) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4, 40, 40, 50, 50);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(44, 62, 80));
            Font sub = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.GRAY);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font net = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(30, 123, 52));
            Font small = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY);

            String monthName = Month.of(p.getPayMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
            Employee e = p.getEmployee();

            doc.add(new Paragraph("NexusHR", h1));
            doc.add(new Paragraph("Payslip for " + monthName + " " + p.getPayYear(), sub));
            doc.add(new Paragraph(" "));

            PdfPTable info = new PdfPTable(new float[] {1.3f, 2f, 1.3f, 2f});
            info.setWidthPercentage(100);
            info.addCell(cell("Employee", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(e.getFirstName() + " " + e.getLastName(), normal, Element.ALIGN_LEFT, false));
            info.addCell(cell("Employee ID", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(String.valueOf(e.getId()), normal, Element.ALIGN_LEFT, false));
            info.addCell(cell("Designation", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(nullToDash(e.getDesignation()), normal, Element.ALIGN_LEFT, false));
            info.addCell(cell("Department", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(e.getDepartment().getName(), normal, Element.ALIGN_LEFT, false));
            info.addCell(cell("Working days", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(String.valueOf(p.getWorkingDays()), normal, Element.ALIGN_LEFT, false));
            info.addCell(cell("Unpaid days (LOP)", bold, Element.ALIGN_LEFT, true));
            info.addCell(cell(String.valueOf(p.getUnpaidDays()), normal, Element.ALIGN_LEFT, false));
            doc.add(info);
            doc.add(new Paragraph(" "));

            BigDecimal totalDeductions = p.getProvidentFund().add(p.getProfessionalTax()).add(p.getIncomeTax());

            PdfPTable t = new PdfPTable(new float[] {2.4f, 1.2f, 2.4f, 1.2f});
            t.setWidthPercentage(100);
            t.addCell(cell("Earnings", bold, Element.ALIGN_LEFT, true));
            t.addCell(cell("Amount (INR)", bold, Element.ALIGN_RIGHT, true));
            t.addCell(cell("Deductions", bold, Element.ALIGN_LEFT, true));
            t.addCell(cell("Amount (INR)", bold, Element.ALIGN_RIGHT, true));

            row(t, normal, "Basic salary", p.getBasic(), "Provident fund (12% of basic)", p.getProvidentFund());
            row(t, normal, "House rent allowance", p.getHra(), "Professional tax", p.getProfessionalTax());
            row(t, normal, "Other allowances", p.getAllowances(), "Income tax (TDS)", p.getIncomeTax());
            t.addCell(cell("Total earnings", bold, Element.ALIGN_LEFT, true));
            t.addCell(cell(fmt(p.getEarnedGross()), bold, Element.ALIGN_RIGHT, true));
            t.addCell(cell("Total deductions", bold, Element.ALIGN_LEFT, true));
            t.addCell(cell(fmt(totalDeductions), bold, Element.ALIGN_RIGHT, true));
            doc.add(t);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Net pay: INR " + fmt(p.getNetSalary()), net));
            doc.add(new Paragraph("Monthly gross: INR " + fmt(p.getGrossSalary())
                    + "   |   Loss of pay: INR " + fmt(p.getLopDeduction()), normal));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("This is a computer-generated payslip. Tax is calculated with a simplified "
                    + "new-regime illustration and is not tax advice.", small));

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not generate payslip PDF", ex);
        }
    }

    private void row(PdfPTable t, Font f, String l1, BigDecimal v1, String l2, BigDecimal v2) {
        t.addCell(cell(l1, f, Element.ALIGN_LEFT, false));
        t.addCell(cell(fmt(v1), f, Element.ALIGN_RIGHT, false));
        t.addCell(cell(l2, f, Element.ALIGN_LEFT, false));
        t.addCell(cell(fmt(v2), f, Element.ALIGN_RIGHT, false));
    }

    private PdfPCell cell(String text, Font font, int align, boolean header) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setHorizontalAlignment(align);
        c.setPadding(6);
        c.setBorderColor(BORDER);
        if (header) {
            c.setBackgroundColor(HEADER_BG);
        }
        return c;
    }

    private String fmt(BigDecimal v) {
        return String.format(Locale.ENGLISH, "%,.2f", v);
    }

    private String nullToDash(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }
}