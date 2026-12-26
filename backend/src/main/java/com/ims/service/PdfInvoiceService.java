package com.ims.service;

import com.ims.entity.BusinessSettings;
import com.ims.entity.Customer;
import com.ims.entity.GstType;
import com.ims.entity.Invoice;
import com.ims.entity.InvoiceItem;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class PdfInvoiceService {

    private static final Color PRIMARY = new Color(30, 41, 59);       // Slate 800
    private static final Color ACCENT = new Color(79, 70, 229);       // Indigo 600
    private static final Color LIGHT_BG = new Color(241, 245, 249);   // Slate 100
    private static final Color BORDER = new Color(203, 213, 225);     // Slate 300
    private static final Color MUTED = new Color(100, 116, 139);      // Slate 500
    private static final Color SUCCESS = new Color(21, 128, 61);      // Green 700
    private static final Color DANGER = new Color(185, 28, 28);       // Red 700
    private static final Color WARNING = new Color(180, 83, 9);       // Amber 700

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##,##0.00");

    private final InvoiceService invoiceService;
    private final SettingsService settingsService;
    private final ArEngineeringPdfTemplate arEngineeringPdfTemplate;

    @Value("${app.pdf.ar-engineering-customer-id:}")
    private String arEngineeringCustomerId;

    @Value("${app.pdf.ar-engineering-gstin:27BRJPP0821M1ZH}")
    private String arEngineeringGstin;

    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice invoice = invoiceService.findDetailOrThrow(invoiceId);
        if (isArEngineeringCustomer(invoice.getCustomer())) {
            return arEngineeringPdfTemplate.generate(invoice);
        }
        BusinessSettings company = settingsService.getEntity();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 32, 32, 32, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.WHITE);
            Font subHeaderFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(226, 232, 240));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, MUTED);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, PRIMARY);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 9, PRIMARY);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
            Font tableHeadFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, PRIMARY);
            Font tableBodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8, PRIMARY);

            // 1. Header Banner
            PdfPTable banner = new PdfPTable(new float[]{62f, 38f});
            banner.setWidthPercentage(100);

            PdfPCell companyCell = new PdfPCell();
            companyCell.setBackgroundColor(PRIMARY);
            companyCell.setBorder(Rectangle.NO_BORDER);
            companyCell.setPadding(14);
            companyCell.addElement(new Paragraph(company.getCompanyName(), titleFont));
            String addr = company.getAddress() + ", " + company.getCity() + ", " + company.getState()
                    + (company.getPincode() != null ? " - " + company.getPincode() : "");
            companyCell.addElement(new Paragraph(addr, subHeaderFont));
            String contact = (company.getPhone() != null ? "Phone: " + company.getPhone() + "  |  " : "")
                    + (company.getEmail() != null ? "Email: " + company.getEmail() : "");
            if (!contact.isBlank()) {
                companyCell.addElement(new Paragraph(contact, subHeaderFont));
            }
            if (company.getGstin() != null && !company.getGstin().isBlank()) {
                companyCell.addElement(new Paragraph("GSTIN: " + company.getGstin(),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(199, 210, 254))));
            }
            banner.addCell(companyCell);

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBackgroundColor(PRIMARY);
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setPadding(14);
            titleCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph taxInv = new Paragraph("TAX INVOICE",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(199, 210, 254)));
            taxInv.setAlignment(Element.ALIGN_RIGHT);
            titleCell.addElement(taxInv);
            Paragraph invNo = new Paragraph(invoice.getInvoiceNumber(),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE));
            invNo.setAlignment(Element.ALIGN_RIGHT);
            titleCell.addElement(invNo);
            Paragraph statusPara = new Paragraph("STATUS: " + invoice.getStatus().name().replace('_', ' '),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE));
            statusPara.setAlignment(Element.ALIGN_RIGHT);
            statusPara.setSpacingBefore(6);
            titleCell.addElement(statusPara);
            banner.addCell(titleCell);
            doc.add(banner);

            // Accent strip
            PdfPTable strip = new PdfPTable(1);
            strip.setWidthPercentage(100);
            PdfPCell stripCell = new PdfPCell(new Phrase(""));
            stripCell.setBackgroundColor(ACCENT);
            stripCell.setFixedHeight(3f);
            stripCell.setBorder(Rectangle.NO_BORDER);
            strip.addCell(stripCell);
            strip.setSpacingAfter(12);
            doc.add(strip);

            // 2. Customer & Invoice Metadata
            PdfPTable infoGrid = new PdfPTable(new float[]{54f, 46f});
            infoGrid.setWidthPercentage(100);
            infoGrid.setSpacingAfter(14);

            PdfPCell billTo = new PdfPCell();
            billTo.setBorderColor(BORDER);
            billTo.setPadding(10);
            billTo.addElement(new Paragraph("BILL TO", labelFont));
            Paragraph custName = new Paragraph(invoice.getCustomer().getName(),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY));
            custName.setSpacingBefore(2);
            billTo.addElement(custName);
            String custAddr = invoice.getCustomer().getAddress() + ", " + invoice.getCustomer().getCity()
                    + ", " + invoice.getCustomer().getState()
                    + (invoice.getCustomer().getPincode() != null ? " - " + invoice.getCustomer().getPincode() : "");
            billTo.addElement(new Paragraph(custAddr, normalFont));
            billTo.addElement(new Paragraph("Mobile: " + invoice.getCustomer().getMobile(), normalFont));
            if (invoice.getCustomer().getEmail() != null) {
                billTo.addElement(new Paragraph("Email: " + invoice.getCustomer().getEmail(), normalFont));
            }
            if (invoice.getCustomer().getGstin() != null && !invoice.getCustomer().getGstin().isBlank()) {
                billTo.addElement(new Paragraph("GSTIN: " + invoice.getCustomer().getGstin(), boldFont));
            }
            infoGrid.addCell(billTo);

            PdfPCell meta = new PdfPCell();
            meta.setBorderColor(BORDER);
            meta.setBackgroundColor(LIGHT_BG);
            meta.setPadding(10);
            PdfPTable metaInner = new PdfPTable(new float[]{46f, 54f});
            metaInner.setWidthPercentage(100);
            addMetaRow(metaInner, "Invoice Number", invoice.getInvoiceNumber(), labelFont, boldFont);
            addMetaRow(metaInner, "Invoice Date", invoice.getInvoiceDate().format(DATE_FMT), labelFont, normalFont);
            addMetaRow(metaInner, "Due Date", invoice.getDueDate().format(DATE_FMT), labelFont, normalFont);
            addMetaRow(metaInner, "Seller State", invoice.getSellerState(), labelFont, normalFont);
            addMetaRow(metaInner, "Place of Supply", invoice.getPlaceOfSupply(), labelFont, normalFont);
            addMetaRow(metaInner, "GST Type",
                    invoice.getGstType() == GstType.INTRA_STATE ? "Intra-State (CGST + SGST)" : "Inter-State (IGST)",
                    labelFont, boldFont);
            meta.addElement(metaInner);
            infoGrid.addCell(meta);
            doc.add(infoGrid);

            // 3. Items Table
            boolean isIntra = invoice.getGstType() == GstType.INTRA_STATE;
            float[] widths = isIntra
                    ? new float[]{4f, 22f, 10f, 6f, 10f, 7f, 11f, 9.5f, 9.5f, 11f}
                    : new float[]{4f, 26f, 10f, 6f, 11f, 8f, 12f, 11f, 12f};

            PdfPTable itemsTable = new PdfPTable(widths);
            itemsTable.setWidthPercentage(100);
            itemsTable.setHeaderRows(1);
            itemsTable.setSpacingAfter(12);

            addTableHeader(itemsTable, "#", tableHeadFont, Element.ALIGN_CENTER);
            addTableHeader(itemsTable, "Item Description", tableHeadFont, Element.ALIGN_LEFT);
            addTableHeader(itemsTable, "HSN/SAC", tableHeadFont, Element.ALIGN_CENTER);
            addTableHeader(itemsTable, "Qty", tableHeadFont, Element.ALIGN_RIGHT);
            addTableHeader(itemsTable, "Rate (Rs.)", tableHeadFont, Element.ALIGN_RIGHT);
            addTableHeader(itemsTable, "Disc.", tableHeadFont, Element.ALIGN_RIGHT);
            addTableHeader(itemsTable, "Taxable (Rs.)", tableHeadFont, Element.ALIGN_RIGHT);
            if (isIntra) {
                addTableHeader(itemsTable, "CGST", tableHeadFont, Element.ALIGN_RIGHT);
                addTableHeader(itemsTable, "SGST", tableHeadFont, Element.ALIGN_RIGHT);
            } else {
                addTableHeader(itemsTable, "IGST", tableHeadFont, Element.ALIGN_RIGHT);
            }
            addTableHeader(itemsTable, "Total (Rs.)", tableHeadFont, Element.ALIGN_RIGHT);

            int idx = 1;
            for (InvoiceItem item : invoice.getItems()) {
                Color rowBg = (idx % 2 == 0) ? new Color(248, 250, 252) : Color.WHITE;
                addBodyCell(itemsTable, String.valueOf(idx), tableBodyFont, Element.ALIGN_CENTER, rowBg);
                String desc = item.getProductName()
                        + (item.getProductCode() != null ? "\n(" + item.getProductCode() + ")" : "");
                addBodyCell(itemsTable, desc, tableBodyFont, Element.ALIGN_LEFT, rowBg);
                addBodyCell(itemsTable, item.getHsnSacCode() != null ? item.getHsnSacCode() : "-",
                        tableBodyFont, Element.ALIGN_CENTER, rowBg);
                addBodyCell(itemsTable, item.getQuantity().stripTrailingZeros().toPlainString(),
                        tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                addBodyCell(itemsTable, fmt(item.getUnitPrice()), tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                addBodyCell(itemsTable, item.getDiscountPercent().compareTo(BigDecimal.ZERO) > 0
                        ? item.getDiscountPercent().stripTrailingZeros().toPlainString() + "%" : "-",
                        tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                addBodyCell(itemsTable, fmt(item.getTaxableAmount()), tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                if (isIntra) {
                    addBodyCell(itemsTable, fmt(item.getCgstAmount()) + "\n(" + strip(item.getCgstRate()) + "%)",
                            tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                    addBodyCell(itemsTable, fmt(item.getSgstAmount()) + "\n(" + strip(item.getSgstRate()) + "%)",
                            tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                } else {
                    addBodyCell(itemsTable, fmt(item.getIgstAmount()) + "\n(" + strip(item.getIgstRate()) + "%)",
                            tableBodyFont, Element.ALIGN_RIGHT, rowBg);
                }
                addBodyCell(itemsTable, fmt(item.getLineTotal()),
                        FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, PRIMARY), Element.ALIGN_RIGHT, rowBg);
                idx++;
            }
            doc.add(itemsTable);

            // 4. Summary & Bank/Words
            PdfPTable bottomGrid = new PdfPTable(new float[]{55f, 45f});
            bottomGrid.setWidthPercentage(100);
            bottomGrid.setSpacingAfter(14);

            PdfPCell leftBox = new PdfPCell();
            leftBox.setBorder(Rectangle.NO_BORDER);
            leftBox.setPaddingRight(12);

            Paragraph wordsLabel = new Paragraph("AMOUNT IN WORDS", labelFont);
            leftBox.addElement(wordsLabel);
            Paragraph wordsVal = new Paragraph("Indian Rupees " + convertToWords(invoice.getGrandTotal()) + " Only", boldFont);
            wordsVal.setSpacingAfter(10);
            leftBox.addElement(wordsVal);

            if (company.getBankName() != null || company.getBankAccountNo() != null) {
                PdfPTable bankTbl = new PdfPTable(1);
                bankTbl.setWidthPercentage(100);
                PdfPCell bankCell = new PdfPCell();
                bankCell.setBackgroundColor(LIGHT_BG);
                bankCell.setBorderColor(BORDER);
                bankCell.setPadding(8);
                bankCell.addElement(new Paragraph("BANK DETAILS", labelFont));
                if (company.getBankName() != null) {
                    bankCell.addElement(new Paragraph("Bank: " + company.getBankName(), normalFont));
                }
                if (company.getBankAccountNo() != null) {
                    bankCell.addElement(new Paragraph("A/C No: " + company.getBankAccountNo(), normalFont));
                }
                if (company.getBankIfsc() != null) {
                    bankCell.addElement(new Paragraph("IFSC: " + company.getBankIfsc(), normalFont));
                }
                bankTbl.addCell(bankCell);
                leftBox.addElement(bankTbl);
            }

            if (invoice.getNotes() != null && !invoice.getNotes().isBlank()) {
                Paragraph notesTitle = new Paragraph("NOTES", labelFont);
                notesTitle.setSpacingBefore(8);
                leftBox.addElement(notesTitle);
                leftBox.addElement(new Paragraph(invoice.getNotes(), smallFont));
            }
            bottomGrid.addCell(leftBox);

            PdfPCell rightBox = new PdfPCell();
            rightBox.setBorderColor(BORDER);
            rightBox.setPadding(0);
            PdfPTable totals = new PdfPTable(new float[]{55f, 45f});
            totals.setWidthPercentage(100);
            addTotalRow(totals, "Subtotal", "Rs. " + fmt(invoice.getSubtotal()), normalFont, normalFont, Color.WHITE);
            addTotalRow(totals, "Total Discount", "- Rs. " + fmt(invoice.getTotalDiscount()), normalFont, normalFont, Color.WHITE);
            addTotalRow(totals, "Taxable Amount", "Rs. " + fmt(invoice.getTaxableAmount()), boldFont, boldFont, LIGHT_BG);
            if (isIntra) {
                addTotalRow(totals, "CGST", "Rs. " + fmt(invoice.getCgstAmount()), normalFont, normalFont, Color.WHITE);
                addTotalRow(totals, "SGST", "Rs. " + fmt(invoice.getSgstAmount()), normalFont, normalFont, Color.WHITE);
            } else {
                addTotalRow(totals, "IGST", "Rs. " + fmt(invoice.getIgstAmount()), normalFont, normalFont, Color.WHITE);
            }
            addTotalRow(totals, "Total Tax", "Rs. " + fmt(invoice.getTotalTax()), boldFont, boldFont, LIGHT_BG);

            // Grand total bar
            PdfPCell gtLabel = new PdfPCell(new Phrase("GRAND TOTAL", totalFont));
            gtLabel.setBackgroundColor(PRIMARY);
            gtLabel.setBorder(Rectangle.NO_BORDER);
            gtLabel.setPadding(8);
            totals.addCell(gtLabel);
            PdfPCell gtVal = new PdfPCell(new Phrase("Rs. " + fmt(invoice.getGrandTotal()), totalFont));
            gtVal.setBackgroundColor(PRIMARY);
            gtVal.setBorder(Rectangle.NO_BORDER);
            gtVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            gtVal.setPadding(8);
            totals.addCell(gtVal);

            addTotalRow(totals, "Amount Paid", "Rs. " + fmt(invoice.getPaidAmount()),
                    boldFont, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SUCCESS), Color.WHITE);
            Color balColor = invoice.getBalanceAmount().compareTo(BigDecimal.ZERO) > 0 ? DANGER : SUCCESS;
            addTotalRow(totals, "Balance Due", "Rs. " + fmt(invoice.getBalanceAmount()),
                    boldFont, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, balColor), LIGHT_BG);
            rightBox.addElement(totals);
            bottomGrid.addCell(rightBox);
            doc.add(bottomGrid);

            // 5. Terms & Signatory
            PdfPTable footerGrid = new PdfPTable(new float[]{68f, 32f});
            footerGrid.setWidthPercentage(100);
            PdfPCell termsCell = new PdfPCell();
            termsCell.setBorderColor(BORDER);
            termsCell.setBorder(Rectangle.TOP);
            termsCell.setPaddingTop(8);
            termsCell.addElement(new Paragraph("TERMS & CONDITIONS", labelFont));
            String terms = company.getTermsAndConditions() != null
                    ? company.getTermsAndConditions()
                    : "Subject to standard business terms and Mumbai jurisdiction.";
            termsCell.addElement(new Paragraph(terms, smallFont));
            footerGrid.addCell(termsCell);

            PdfPCell sigCell = new PdfPCell();
            sigCell.setBorderColor(BORDER);
            sigCell.setBorder(Rectangle.TOP);
            sigCell.setPaddingTop(8);
            sigCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph forCo = new Paragraph("For " + company.getCompanyName(), boldFont);
            forCo.setAlignment(Element.ALIGN_RIGHT);
            sigCell.addElement(forCo);
            Paragraph space = new Paragraph("\n\n\nAuthorized Signatory", smallFont);
            space.setAlignment(Element.ALIGN_RIGHT);
            sigCell.addElement(space);
            footerGrid.addCell(sigCell);
            doc.add(footerGrid);

            Paragraph computerNote = new Paragraph(
                    "\nThis is a computer-generated GST tax invoice.",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 7.5f, MUTED)
            );
            computerNote.setAlignment(Element.ALIGN_CENTER);
            doc.add(computerNote);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate invoice PDF: " + ex.getMessage(), ex);
        }
    }

    boolean isArEngineeringCustomer(Customer customer) {
        if (customer == null) {
            return false;
        }
        if (arEngineeringCustomerId != null && !arEngineeringCustomerId.isBlank() && customer.getId() != null) {
            try {
                if (Long.parseLong(arEngineeringCustomerId.trim()) == customer.getId()) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
                // Ignore invalid non-numeric configuration value
            }
        }
        return arEngineeringGstin != null
                && !arEngineeringGstin.isBlank()
                && customer.getGstin() != null
                && arEngineeringGstin.trim().equalsIgnoreCase(customer.getGstin().trim());
    }

    private void addMetaRow(PdfPTable tbl, String key, String value, Font keyFont, Font valFont) {
        PdfPCell k = new PdfPCell(new Phrase(key, keyFont));
        k.setBorder(Rectangle.NO_BORDER);
        k.setPadding(2);
        tbl.addCell(k);
        PdfPCell v = new PdfPCell(new Phrase(value, valFont));
        v.setBorder(Rectangle.NO_BORDER);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(2);
        tbl.addCell(v);
    }

    private void addTableHeader(PdfPTable tbl, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(LIGHT_BG);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6);
        tbl.addCell(cell);
    }

    private void addBodyCell(PdfPTable tbl, String text, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        cell.setPadding(5);
        tbl.addCell(cell);
    }

    private void addTotalRow(PdfPTable tbl, String label, String value, Font lf, Font vf, Color bg) {
        PdfPCell l = new PdfPCell(new Phrase(label, lf));
        l.setBackgroundColor(bg);
        l.setBorder(Rectangle.BOTTOM);
        l.setBorderColor(BORDER);
        l.setPadding(6);
        tbl.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase(value, vf));
        v.setBackgroundColor(bg);
        v.setBorder(Rectangle.BOTTOM);
        v.setBorderColor(BORDER);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(6);
        tbl.addCell(v);
    }

    private String fmt(BigDecimal val) {
        return MONEY_FMT.format(val == null ? BigDecimal.ZERO : val.setScale(2, RoundingMode.HALF_UP));
    }

    private String strip(BigDecimal val) {
        return val == null ? "0" : val.stripTrailingZeros().toPlainString();
    }

    private static final String[] UNITS = {
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    };
    private static final String[] TENS = {
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private String convertToWords(BigDecimal amount) {
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        long rupees = rounded.longValue();
        int paise = rounded.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        if (rupees == 0 && paise == 0) {
            return "Zero";
        }
        String result = numberToWords(rupees);
        if (paise > 0) {
            result = result + " and " + numberToWords(paise) + " Paise";
        }
        return result.trim();
    }

    private String numberToWords(long n) {
        if (n == 0) return "Zero";
        StringBuilder sb = new StringBuilder();
        if (n >= 10000000) {
            sb.append(numberToWords(n / 10000000)).append(" Crore ");
            n %= 10000000;
        }
        if (n >= 100000) {
            sb.append(numberToWords(n / 100000)).append(" Lakh ");
            n %= 100000;
        }
        if (n >= 1000) {
            sb.append(numberToWords(n / 1000)).append(" Thousand ");
            n %= 1000;
        }
        if (n >= 100) {
            sb.append(UNITS[(int) (n / 100)]).append(" Hundred ");
            n %= 100;
        }
        if (n > 0) {
            if (n < 20) {
                sb.append(UNITS[(int) n]);
            } else {
                sb.append(TENS[(int) (n / 10)]);
                if (n % 10 > 0) {
                    sb.append(" ").append(UNITS[(int) (n % 10)]);
                }
            }
        }
        return sb.toString().trim();
    }
}
