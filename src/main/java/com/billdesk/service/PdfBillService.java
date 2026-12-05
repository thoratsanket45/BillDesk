package com.billdesk.service;

import com.billdesk.model.Bill;
import com.billdesk.model.BillLine;
import com.billdesk.model.Business;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

@Service
public class PdfBillService {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
    private static final Font MUTED_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

    public byte[] generateBillPdf(Business business, Bill bill) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, baos);
        document.open();

        // Header
        PdfPTable headerTable = new PdfPTable(2);
        headerTable.setWidthPercentage(100);
        headerTable.setWidths(new float[]{60f, 40f});

        PdfPCell bizCell = new PdfPCell();
        bizCell.setBorder(Rectangle.NO_BORDER);
        bizCell.addElement(new Paragraph(business.getName(), TITLE_FONT));
        bizCell.addElement(new Paragraph(business.getAddress(), BODY_FONT));
        bizCell.addElement(new Paragraph("Phone: " + business.getPhone(), BODY_FONT));
        if (StringUtils.hasText(business.getGstin())) {
            bizCell.addElement(new Paragraph("GSTIN: " + business.getGstin(), HEADER_FONT));
        }

        PdfPCell invCell = new PdfPCell();
        invCell.setBorder(Rectangle.NO_BORDER);
        invCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph invLabel = new Paragraph("TAX INVOICE", MUTED_FONT);
        invLabel.setAlignment(Element.ALIGN_RIGHT);
        Paragraph billNo = new Paragraph("Bill #" + bill.getBillNumber(), TITLE_FONT);
        billNo.setAlignment(Element.ALIGN_RIGHT);
        Paragraph billDate = new Paragraph("Date: " + bill.getBillDate(), BODY_FONT);
        billDate.setAlignment(Element.ALIGN_RIGHT);
        invCell.addElement(invLabel);
        invCell.addElement(billNo);
        invCell.addElement(billDate);

        headerTable.addCell(bizCell);
        headerTable.addCell(invCell);
        document.add(headerTable);

        document.add(new Paragraph(" "));

        // Customer
        Paragraph custLabel = new Paragraph("Billed To:", MUTED_FONT);
        Paragraph custName = new Paragraph(bill.getCustomerName(), HEADER_FONT);
        document.add(custLabel);
        document.add(custName);
        if (StringUtils.hasText(bill.getCustomerPhone())) {
            document.add(new Paragraph("Phone: " + bill.getCustomerPhone(), BODY_FONT));
        }

        document.add(new Paragraph(" "));

        // Line items table
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{6f, 34f, 10f, 14f, 10f, 12f, 14f});

        addHeaderCell(table, "#", Element.ALIGN_LEFT);
        addHeaderCell(table, "Description", Element.ALIGN_LEFT);
        addHeaderCell(table, "Qty", Element.ALIGN_RIGHT);
        addHeaderCell(table, "Rate", Element.ALIGN_RIGHT);
        addHeaderCell(table, "GST %", Element.ALIGN_RIGHT);
        addHeaderCell(table, "Tax", Element.ALIGN_RIGHT);
        addHeaderCell(table, "Total", Element.ALIGN_RIGHT);

        int idx = 1;
        for (BillLine line : bill.getLines()) {
            addBodyCell(table, String.valueOf(idx++), Element.ALIGN_LEFT);
            addBodyCell(table, line.getDescription(), Element.ALIGN_LEFT);
            addBodyCell(table, line.getQuantity().toPlainString(), Element.ALIGN_RIGHT);
            addBodyCell(table, formatRs(line.getUnitPrice()), Element.ALIGN_RIGHT);
            addBodyCell(table, line.getGstPercent().toPlainString() + "%", Element.ALIGN_RIGHT);
            addBodyCell(table, formatRs(line.getLineTax()), Element.ALIGN_RIGHT);
            addBodyCell(table, formatRs(line.getLineTotal()), Element.ALIGN_RIGHT);
        }
        document.add(table);

        document.add(new Paragraph(" "));

        // Totals
        PdfPTable totalsTable = new PdfPTable(2);
        totalsTable.setWidthPercentage(42);
        totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalsTable.setWidths(new float[]{55f, 45f});

        addTotalRow(totalsTable, "Subtotal", formatRs(bill.getSubtotal()), false);
        if (bill.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            addTotalRow(totalsTable, "Discount", "-" + formatRs(bill.getDiscountAmount()), false);
        }
        addTotalRow(totalsTable, "Total GST", formatRs(bill.getTaxAmount()), false);
        addTotalRow(totalsTable, "Grand Total", formatRs(bill.getTotalAmount()), true);
        document.add(totalsTable);

        if (StringUtils.hasText(bill.getNotes())) {
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Notes: " + bill.getNotes(), MUTED_FONT));
        }

        document.close();
        return baos.toByteArray();
    }

    private static void addHeaderCell(PdfPTable table, String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, HEADER_FONT));
        cell.setBackgroundColor(new Color(240, 242, 245));
        cell.setHorizontalAlignment(align);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private static void addBodyCell(PdfPTable table, String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY_FONT));
        cell.setHorizontalAlignment(align);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private static void addTotalRow(PdfPTable table, String label, String value, boolean bold) {
        Font font = bold ? HEADER_FONT : BODY_FONT;
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setBorder(bold ? Rectangle.TOP : Rectangle.NO_BORDER);
        c1.setPadding(4);
        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setBorder(bold ? Rectangle.TOP : Rectangle.NO_BORDER);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c2.setPadding(4);
        table.addCell(c1);
        table.addCell(c2);
    }

    private static String formatRs(BigDecimal amount) {
        return "Rs. " + amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
