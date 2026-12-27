package com.ims.service;

import com.ims.entity.Business;
import com.ims.entity.Customer;
import com.ims.entity.GstType;
import com.ims.entity.Invoice;
import com.ims.entity.InvoiceItem;
import com.ims.entity.InvoiceTemplateType;
import com.lowagie.text.*;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Customer-specific GST Tax Invoice PDF template for A.R. ENGINEERING.
 * Visually replicates the reference layout (Invoice_56.pdf) using OpenPDF
 * while populating all customer, invoice, item, and GST data dynamically.
 */
@Component
public class ArEngineeringPdfTemplate implements InvoiceTemplateRenderer {

    @Override
    public InvoiceTemplateType templateType() {
        return InvoiceTemplateType.AR_ENGINEERING_CLASSIC;
    }

    @Override
    public byte[] render(Invoice invoice) {
        return generate(invoice);
    }

    private static final Color GST_BOX_BG = new Color(255, 253, 240); // Subtle cream tint matching reference
    private static final Color BLACK = Color.BLACK;

    private static final int MIN_TABLE_ROWS = 11; // 7 items + 4 blank rows in reference
    private static final int GSTIN_BOX_COUNT = 15;
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Pattern CHALLAN_PATTERN = Pattern.compile(
            "(?im)^\\s*challan\\s*(?:no\\.?|number)?\\s*[:\\-]\\s*(.+?)\\s*$"
    );

    private static final String[] UNICODE_FONT_CANDIDATES = {
            "C:\\Windows\\Fonts\\arial.ttf",
            "C:\\Windows\\Fonts\\segoeui.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
    };
    private static final String[] UNICODE_BOLD_FONT_CANDIDATES = {
            "C:\\Windows\\Fonts\\arialbd.ttf",
            "C:\\Windows\\Fonts\\segoeuib.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
    };

    public byte[] generate(Invoice invoice) {
        FontBundle fonts = loadFonts();
        String currencyPrefix = fonts.supportsRupeeGlyph ? "\u20B9 " : "Rs. ";

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 34, 34, 28, 24);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Business b = invoice.getBusiness();
            String sellerName = pick(invoice.getSellerName(), b != null ? b.getName() : "A.R. ENGINEERING");
            String sellerTagline = pick(invoice.getSellerLegalName(), b != null ? b.getLegalName() : "WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS");
            String sellerAddr = pick(invoice.getSellerAddress(), b != null ? b.getAddress() : "");
            String sellerPin = pick(invoice.getSellerPincode(), b != null ? b.getPincode() : "");
            String fullAddr = sellerAddr + (!sellerPin.isBlank() && !sellerAddr.contains(sellerPin) ? " " + sellerPin : "");
            String sellerEmail = pick(invoice.getSellerEmail(), b != null ? b.getEmail() : "");
            String sellerGstin = pick(invoice.getSellerGstin(), b != null ? b.getGstin() : "");

            // 1. Centered Company Header (matches Invoice_56.pdf, populated from seller snapshot)
            addCenteredParagraph(doc, "GST TAX INVOICE", fonts.headerBold, 0f, 1f);
            addCenteredParagraph(doc, "(Rule 7 / Section 31 of GST)", fonts.headerBold, 0f, 8f);
            addCenteredParagraph(doc, sellerName, fonts.companyTitle, 0f, 6f);
            if (!sellerTagline.isBlank()) {
                addCenteredParagraph(doc, sellerTagline, fonts.headerSub, 0f, 1.5f);
            }
            if (!fullAddr.isBlank()) {
                addCenteredParagraph(doc, fullAddr, fonts.headerMeta, 0f, 1.5f);
            }
            if (!sellerEmail.isBlank()) {
                addCenteredParagraph(doc, "Email: " + sellerEmail, fonts.headerMeta, 0f, 1.5f);
            }
            if (!sellerGstin.isBlank()) {
                addCenteredParagraph(doc, "GSTIN No: " + sellerGstin, fonts.headerMetaBold, 0f, 10f);
            }

            // 2. Customer & Invoice Info Box
            doc.add(buildInfoBox(invoice, fonts));

            // 3. Items Table (Sr No | Description | HSN | Qty | Rate | Amount)
            PdfPTable itemsTable = buildItemsTable(invoice.getItems(), fonts);
            itemsTable.setSpacingBefore(8f);
            itemsTable.setSpacingAfter(10f);
            doc.add(itemsTable);

            // 4. GST & Totals Block (no border, label left / value right)
            doc.add(buildTotalsBlock(invoice, fonts, currencyPrefix));

            // 5. Bank Details
            doc.add(buildBankDetails(invoice, fonts));

            // 6. Terms & Conditions
            doc.add(buildTermsAndConditions(invoice, fonts));

            // 7. Signature Footer
            doc.add(buildSignatureFooter(sellerName, fonts));

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate A.R. ENGINEERING invoice PDF: " + ex.getMessage(), ex);
        }
    }

    private PdfPTable buildInfoBox(Invoice invoice, FontBundle fonts) throws DocumentException {
        Customer c = invoice.getCustomer();
        PdfPTable outer = new PdfPTable(new float[]{64f, 36f});
        outer.setWidthPercentage(100);

        // Left side: M/s & Party GST No
        PdfPCell leftWrapper = new PdfPCell();
        leftWrapper.setPadding(0);
        leftWrapper.setBorderColor(BLACK);
        leftWrapper.setBorderWidth(0.75f);

        PdfPTable leftInner = new PdfPTable(new float[]{28f, 72f});
        leftInner.setWidthPercentage(100);

        // M/s Row
        leftInner.addCell(infoCell("M/s", fonts.bold9, true, true, 6f, 7f));
        String customerLine = buildCustomerDisplay(c);
        leftInner.addCell(infoCell(customerLine, fonts.bold9, false, true, 6f, 7f));

        // Party GST No Row with 15 character boxes
        PdfPCell gstLabel = infoCell("Party GST No", fonts.bold9, true, false, 7f, 8f);
        gstLabel.setVerticalAlignment(Element.ALIGN_MIDDLE);
        leftInner.addCell(gstLabel);

        PdfPCell gstBoxWrapper = new PdfPCell();
        gstBoxWrapper.setBorder(Rectangle.NO_BORDER);
        gstBoxWrapper.setPadding(6f);
        gstBoxWrapper.setVerticalAlignment(Element.ALIGN_MIDDLE);
        gstBoxWrapper.addElement(buildGstinCharacterBoxes(c.getGstin(), fonts));
        leftInner.addCell(gstBoxWrapper);

        leftWrapper.addElement(leftInner);
        outer.addCell(leftWrapper);

        // Right side: Invoice No, Date, Challan No.
        PdfPCell rightWrapper = new PdfPCell();
        rightWrapper.setPadding(0);
        rightWrapper.setBorderColor(BLACK);
        rightWrapper.setBorderWidth(0.75f);

        PdfPTable rightInner = new PdfPTable(new float[]{42f, 58f});
        rightInner.setWidthPercentage(100);

        rightInner.addCell(metaCell("Invoice No", fonts.bold9, false, 6f, 5f));
        rightInner.addCell(metaCell(safe(invoice.getInvoiceNumber()), fonts.bold9, false, 6f, 5f));

        rightInner.addCell(metaCell("Date", fonts.bold9, false, 4f, 4f));
        rightInner.addCell(metaCell(invoice.getInvoiceDate().format(ISO_DATE), fonts.bold9, false, 4f, 4f));

        String challan = (invoice.getChallanNo() != null && !invoice.getChallanNo().isBlank())
                ? invoice.getChallanNo().trim()
                : extractChallanNo(invoice.getNotes());
        rightInner.addCell(metaCell("Challan No.", fonts.bold9, false, 4f, 6f));
        rightInner.addCell(metaCell(challan, fonts.bold9, false, 4f, 6f));

        rightWrapper.addElement(rightInner);
        outer.addCell(rightWrapper);

        return outer;
    }

    private PdfPTable buildGstinCharacterBoxes(String gstin, FontBundle fonts) throws DocumentException {
        String normalized = gstin == null ? "" : gstin.trim().toUpperCase();
        // Fixed 15-cell box row matching reference PDF Party GST No box
        PdfPTable outerBox = new PdfPTable(1);
        outerBox.setWidthPercentage(66f);
        outerBox.setHorizontalAlignment(Element.ALIGN_LEFT);

        PdfPTable chars = new PdfPTable(GSTIN_BOX_COUNT);
        chars.setWidthPercentage(100f);
        for (int i = 0; i < GSTIN_BOX_COUNT; i++) {
            String ch = i < normalized.length() ? String.valueOf(normalized.charAt(i)) : " ";
            PdfPCell cell = new PdfPCell(new Phrase(ch, fonts.gstinChar));
            cell.setBackgroundColor(GST_BOX_BG);
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setPaddingTop(3f);
            cell.setPaddingBottom(3f);
            cell.setPaddingLeft(0.5f);
            cell.setPaddingRight(0.5f);
            chars.addCell(cell);
        }

        PdfPCell container = new PdfPCell(chars);
        container.setBorderColor(BLACK);
        container.setBorderWidth(0.75f);
        container.setBackgroundColor(GST_BOX_BG);
        container.setPadding(1f);
        outerBox.addCell(container);
        return outerBox;
    }

    private PdfPTable buildItemsTable(List<InvoiceItem> items, FontBundle fonts) throws DocumentException {
        // Exact column proportions matching Invoice_56.pdf
        PdfPTable table = new PdfPTable(new float[]{8f, 48f, 10f, 10f, 11f, 13f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);

        String[] headers = {"Sr No", "Description", "HSN", "Qty", "Rate", "Amount"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, fonts.bold9));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setBorderColor(BLACK);
            cell.setBorderWidth(0.75f);
            cell.setPaddingTop(7f);
            cell.setPaddingBottom(7f);
            table.addCell(cell);
        }

        int rowCount = Math.max(MIN_TABLE_ROWS, items.size());
        for (int i = 0; i < rowCount; i++) {
            if (i < items.size()) {
                InvoiceItem item = items.get(i);
                table.addCell(gridCell(String.valueOf(i + 1), fonts.regular9));
                table.addCell(gridCell(safe(item.getProductName()), fonts.regular9));
                table.addCell(gridCell(item.getHsnSacCode() != null ? item.getHsnSacCode() : "", fonts.regular9));
                table.addCell(gridCell(formatQty(item.getQuantity()), fonts.regular9));
                table.addCell(gridCell(formatMoney(item.getUnitPrice()), fonts.regular9));
                table.addCell(gridCell(formatMoney(item.getTaxableAmount()), fonts.regular9));
            } else {
                for (int col = 0; col < 6; col++) {
                    PdfPCell blank = new PdfPCell(new Phrase(" ", fonts.regular9));
                    blank.setBorderColor(BLACK);
                    blank.setBorderWidth(0.75f);
                    blank.setFixedHeight(19f);
                    table.addCell(blank);
                }
            }
        }
        return table;
    }

    private PdfPTable buildTotalsBlock(Invoice invoice, FontBundle fonts, String currencyPrefix) {
        PdfPTable tbl = new PdfPTable(new float[]{68f, 32f});
        tbl.setWidthPercentage(100);
        tbl.setSpacingAfter(14f);

        addTotalRow(tbl, "Total Amount:", currencyPrefix + formatMoney(invoice.getTaxableAmount()),
                fonts.bold9, fonts.bold9);

        if (invoice.getGstType() == GstType.INTRA_STATE) {
            String cgstLabel = buildTaxLabel("CGST", invoice.getItems(), true);
            String sgstLabel = buildTaxLabel("SGST", invoice.getItems(), false);
            addTotalRow(tbl, cgstLabel, currencyPrefix + formatMoney(invoice.getCgstAmount()),
                    fonts.regular9, fonts.regular9);
            addTotalRow(tbl, sgstLabel, currencyPrefix + formatMoney(invoice.getSgstAmount()),
                    fonts.regular9, fonts.regular9);
        } else {
            String igstLabel = buildIgstLabel(invoice.getItems());
            addTotalRow(tbl, igstLabel, currencyPrefix + formatMoney(invoice.getIgstAmount()),
                    fonts.regular9, fonts.regular9);
        }

        addTotalRow(tbl, "Grand Total", currencyPrefix + formatMoney(invoice.getGrandTotal()),
                fonts.bold9, fonts.bold9);

        return tbl;
    }

    private Paragraph buildBankDetails(Invoice invoice, FontBundle fonts) {
        Business b = invoice.getBusiness();
        String bank = pick(invoice.getSellerBankName(), b != null ? b.getBankName() : "");
        String branch = pick(invoice.getSellerBankBranch(), b != null ? b.getBankBranch() : "");
        String acct = pick(invoice.getSellerBankAccountNo(), b != null ? b.getBankAccountNo() : "");
        String ifsc = pick(invoice.getSellerBankIfsc(), b != null ? b.getBankIfsc() : "");

        Paragraph p = new Paragraph();
        p.setLeading(12.5f);
        p.setSpacingAfter(12f);
        p.add(new Chunk("Bank Details\n\n", fonts.bold9));
        if (!bank.isBlank()) { p.add(new Chunk("Bank: ", fonts.bold85)); p.add(new Chunk(bank + "\n", fonts.regular85)); }
        if (!branch.isBlank()) { p.add(new Chunk("Branch: ", fonts.bold85)); p.add(new Chunk(branch + "\n", fonts.regular85)); }
        if (!acct.isBlank()) { p.add(new Chunk("A/C No: ", fonts.bold85)); p.add(new Chunk(acct + "\n", fonts.regular85)); }
        if (!ifsc.isBlank()) { p.add(new Chunk("IFSC: ", fonts.bold85)); p.add(new Chunk(ifsc, fonts.regular85)); }
        return p;
    }

    private Paragraph buildTermsAndConditions(Invoice invoice, FontBundle fonts) {
        Business b = invoice.getBusiness();
        String defaultTerms =
                "1. Interest @24% p.a. will be charged if payment is not made within 30 days.\n" +
                "2. Product once sold will not be taken back or exchanged under any circumstances.\n" +
                "3. Do not hand over any product to any person on our behalf without written permission.\n" +
                "4. We reserve lien on the product supplied until full payment is received.\n" +
                "5. Cheque accepted subject to realization.\n" +
                "6. Subject to Mumbai Jurisdiction.";
        String terms = pick(invoice.getSellerTerms(), b != null ? b.getTermsAndConditions() : defaultTerms);
        if (terms.isBlank()) terms = defaultTerms;

        Paragraph p = new Paragraph();
        p.setLeading(11.5f);
        p.setSpacingAfter(8f);
        p.add(new Chunk("Terms & Conditions\n\n", fonts.bold85));
        p.add(new Chunk(terms, fonts.terms8));
        return p;
    }

    private Paragraph buildSignatureFooter(String sellerName, FontBundle fonts) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_RIGHT);
        p.setLeading(14f);
        p.add(new Chunk("For " + sellerName + "\n\n\n", fonts.regular9));
        p.add(new Chunk("_________________________", fonts.regular9));
        return p;
    }

    private String pick(String snapshot, String fallback) {
        if (snapshot != null && !snapshot.isBlank()) return snapshot.trim();
        return fallback != null ? fallback.trim() : "";
    }

    private void addCenteredParagraph(Document doc, String text, Font font, float before, float after)
            throws DocumentException {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(before);
        p.setSpacingAfter(after);
        doc.add(p);
    }

    private PdfPCell infoCell(String text, Font font, boolean rightBorder, boolean bottomBorder, float padTop, float padBottom) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        if (rightBorder) {
            cell.enableBorderSide(Rectangle.RIGHT);
        }
        if (bottomBorder) {
            cell.enableBorderSide(Rectangle.BOTTOM);
        }
        cell.setBorderColor(BLACK);
        cell.setBorderWidth(0.75f);
        cell.setPaddingTop(padTop);
        cell.setPaddingBottom(padBottom);
        cell.setPaddingLeft(6f);
        cell.setPaddingRight(6f);
        return cell;
    }

    private PdfPCell metaCell(String text, Font font, boolean bottomBorder, float padTop, float padBottom) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(bottomBorder ? Rectangle.BOTTOM : Rectangle.NO_BORDER);
        cell.setBorderColor(BLACK);
        cell.setBorderWidth(0.75f);
        cell.setPaddingTop(padTop);
        cell.setPaddingBottom(padBottom);
        cell.setPaddingLeft(7f);
        cell.setPaddingRight(7f);
        return cell;
    }

    private PdfPCell gridCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(BLACK);
        cell.setBorderWidth(0.75f);
        cell.setPaddingTop(5.5f);
        cell.setPaddingBottom(5.5f);
        cell.setPaddingLeft(4f);
        cell.setPaddingRight(4f);
        return cell;
    }

    private void addTotalRow(PdfPTable tbl, String label, String value, Font labelFont, Font valFont) {
        PdfPCell l = new PdfPCell(new Phrase(label, labelFont));
        l.setBorder(Rectangle.NO_BORDER);
        l.setPadding(1.5f);
        tbl.addCell(l);

        PdfPCell v = new PdfPCell(new Phrase(value, valFont));
        v.setBorder(Rectangle.NO_BORDER);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(1.5f);
        tbl.addCell(v);
    }

    private String buildCustomerDisplay(Customer c) {
        StringBuilder sb = new StringBuilder();
        if (c.getName() != null && !c.getName().isBlank()) {
            sb.append(c.getName().trim());
        }
        if (c.getAddress() != null && !c.getAddress().isBlank()) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(c.getAddress().trim());
        }
        if (c.getCity() != null && !c.getCity().isBlank()) {
            String city = c.getCity().trim();
            if (!sb.toString().toLowerCase().contains(city.toLowerCase())) {
                sb.append(" ").append(city);
            }
        }
        return sb.toString();
    }

    /**
     * Reads an optional "Challan No: ..." line from invoice notes without changing the DB schema.
     */
    String extractChallanNo(String notes) {
        if (notes == null || notes.isBlank()) {
            return "";
        }
        Matcher m = CHALLAN_PATTERN.matcher(notes);
        return m.find() ? m.group(1).trim() : "";
    }

    private String buildTaxLabel(String prefix, List<InvoiceItem> items, boolean cgst) {
        Set<BigDecimal> rates = items.stream()
                .map(i -> cgst ? i.getCgstRate() : i.getSgstRate())
                .map(r -> r == null ? BigDecimal.ZERO : r.setScale(1, RoundingMode.HALF_UP))
                .collect(Collectors.toSet());
        if (rates.size() == 1) {
            return prefix + " (" + rates.iterator().next().toPlainString() + "%)";
        }
        return prefix;
    }

    private String buildIgstLabel(List<InvoiceItem> items) {
        Set<BigDecimal> rates = items.stream()
                .map(InvoiceItem::getIgstRate)
                .map(r -> r == null ? BigDecimal.ZERO : r.setScale(1, RoundingMode.HALF_UP))
                .collect(Collectors.toSet());
        if (rates.size() == 1) {
            return "IGST (" + rates.iterator().next().toPlainString() + "%)";
        }
        return "IGST";
    }

    private String formatMoney(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String formatQty(BigDecimal qty) {
        if (qty == null) return "0.0";
        BigDecimal scaled = qty.setScale(1, RoundingMode.HALF_UP);
        return qty.stripTrailingZeros().scale() > 1
                ? qty.setScale(2, RoundingMode.HALF_UP).toPlainString()
                : scaled.toPlainString();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private FontBundle loadFonts() {
        String regPath = findFirstExisting(UNICODE_FONT_CANDIDATES);
        String boldPath = findFirstExisting(UNICODE_BOLD_FONT_CANDIDATES);
        if (regPath != null && boldPath != null) {
            try {
                BaseFont regular = BaseFont.createFont(regPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                BaseFont bold = BaseFont.createFont(boldPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                return new FontBundle(regular, bold, true);
            } catch (Exception ignored) {
                // Fall back to standard built-in Helvetica below
            }
        }
        return new FontBundle(null, null, false);
    }

    private String findFirstExisting(String[] paths) {
        for (String p : paths) {
            File f = new File(p);
            if (f.exists() && f.isFile()) {
                return p;
            }
        }
        return null;
    }

    private static final class FontBundle {
        final boolean supportsRupeeGlyph;
        final Font headerBold;
        final Font companyTitle;
        final Font headerSub;
        final Font headerMeta;
        final Font headerMetaBold;
        final Font bold9;
        final Font regular9;
        final Font bold85;
        final Font regular85;
        final Font terms8;
        final Font gstinChar;

        FontBundle(BaseFont regBase, BaseFont boldBase, boolean supportsRupeeGlyph) {
            this.supportsRupeeGlyph = supportsRupeeGlyph;
            if (regBase != null && boldBase != null) {
                this.headerBold = new Font(boldBase, 10f, Font.NORMAL, BLACK);
                this.companyTitle = new Font(boldBase, 14.5f, Font.NORMAL, BLACK);
                this.headerSub = new Font(regBase, 9f, Font.NORMAL, BLACK);
                this.headerMeta = new Font(regBase, 8.5f, Font.NORMAL, BLACK);
                this.headerMetaBold = new Font(boldBase, 8.5f, Font.NORMAL, BLACK);
                this.bold9 = new Font(boldBase, 9f, Font.NORMAL, BLACK);
                this.regular9 = new Font(regBase, 8.8f, Font.NORMAL, BLACK);
                this.bold85 = new Font(boldBase, 8.5f, Font.NORMAL, BLACK);
                this.regular85 = new Font(regBase, 8.5f, Font.NORMAL, BLACK);
                this.terms8 = new Font(regBase, 8f, Font.NORMAL, BLACK);
                this.gstinChar = new Font(boldBase, 8.8f, Font.NORMAL, BLACK);
            } else {
                this.headerBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10f, BLACK);
                this.companyTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14.5f, BLACK);
                this.headerSub = FontFactory.getFont(FontFactory.HELVETICA, 9f, BLACK);
                this.headerMeta = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, BLACK);
                this.headerMetaBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, BLACK);
                this.bold9 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, BLACK);
                this.regular9 = FontFactory.getFont(FontFactory.HELVETICA, 8.8f, BLACK);
                this.bold85 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, BLACK);
                this.regular85 = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, BLACK);
                this.terms8 = FontFactory.getFont(FontFactory.HELVETICA, 8f, BLACK);
                this.gstinChar = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.8f, BLACK);
            }
        }
    }
}
