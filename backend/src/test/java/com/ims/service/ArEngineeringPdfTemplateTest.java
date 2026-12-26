package com.ims.service;

import com.ims.entity.*;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArEngineeringPdfTemplateTest {

    @Test
    @DisplayName("Routes A.R. ENGINEERING customer (by ID or GSTIN) to special template and others to standard template")
    void customerRoutingLogic() {
        InvoiceService invoiceService = mock(InvoiceService.class);
        SettingsService settingsService = mock(SettingsService.class);
        ArEngineeringPdfTemplate arTemplate = new ArEngineeringPdfTemplate();
        PdfInvoiceService pdfService = new PdfInvoiceService(invoiceService, settingsService, arTemplate);

        ReflectionTestUtils.setField(pdfService, "arEngineeringCustomerId", "42");
        ReflectionTestUtils.setField(pdfService, "arEngineeringGstin", "27BRJPP0821M1ZH");

        Customer byId = Customer.builder().id(42L).name("Any Updated Name").gstin("").build();
        Customer byGstin = Customer.builder().id(99L).name("A.R. ENGINEERING").gstin("27BRJPP0821M1ZH").build();
        Customer other = Customer.builder().id(10L).name("Other Client Pvt Ltd").gstin("27AADCS1234F1Z5").build();

        assertThat(pdfService.isArEngineeringCustomer(byId)).isTrue();
        assertThat(pdfService.isArEngineeringCustomer(byGstin)).isTrue();
        assertThat(pdfService.isArEngineeringCustomer(other)).isFalse();
        assertThat(pdfService.isArEngineeringCustomer(null)).isFalse();
    }

    @Test
    @DisplayName("Generates single-page A.R. ENGINEERING PDF matching Invoice_56.pdf layout dynamically")
    void generatesArEngineeringIntraStatePdf() throws Exception {
        InvoiceService invoiceService = mock(InvoiceService.class);
        SettingsService settingsService = mock(SettingsService.class);
        ArEngineeringPdfTemplate arTemplate = new ArEngineeringPdfTemplate();
        PdfInvoiceService pdfService = new PdfInvoiceService(invoiceService, settingsService, arTemplate);
        ReflectionTestUtils.setField(pdfService, "arEngineeringCustomerId", "42");
        ReflectionTestUtils.setField(pdfService, "arEngineeringGstin", "27BRJPP0821M1ZH");

        Customer customer = Customer.builder()
                .id(42L)
                .name("A.R. ENGINEERING")
                .address("Navghar Road, Vasai (East)")
                .city("Vasai")
                .state("Maharashtra")
                .mobile("9820112233")
                .gstin("27BRJPP0821M1ZH")
                .build();

        Invoice invoice = Invoice.builder()
                .id(101L)
                .invoiceNumber("IMS-2026-0101")
                .customer(customer)
                .sellerState("Maharashtra")
                .placeOfSupply("Maharashtra")
                .gstType(GstType.INTRA_STATE)
                .invoiceDate(LocalDate.of(2026, 11, 15))
                .dueDate(LocalDate.of(2026, 12, 15))
                .status(InvoiceStatus.UNPAID)
                .subtotal(new BigDecimal("47985.90"))
                .totalDiscount(BigDecimal.ZERO)
                .taxableAmount(new BigDecimal("47985.90"))
                .cgstAmount(new BigDecimal("4318.73"))
                .sgstAmount(new BigDecimal("4318.73"))
                .igstAmount(BigDecimal.ZERO)
                .totalTax(new BigDecimal("8637.46"))
                .grandTotal(new BigDecimal("56623.36"))
                .paidAmount(BigDecimal.ZERO)
                .balanceAmount(new BigDecimal("56623.36"))
                .notes("Challan No: 10,11,13,14,15")
                .items(List.of(
                        item("20x165 MM MS shafting M12", "9988", "643.0", "7.00", "4501.00", "9.00", "9.00", "0.00"),
                        item("10.7x108 MM MS Rubber", "9988", "9297.0", "1.00", "9297.00", "9.00", "9.00", "0.00"),
                        item("7x61 MM MS Rubber", "9988", "4147.0", "0.70", "2902.90", "9.00", "9.00", "0.00"),
                        item("22 x 27.2 mm ms bush", "9988", "5900.0", "1.80", "10620.00", "9.00", "9.00", "0.00"),
                        item("12x74.7 MM MS Shafting", "9988", "2420.0", "5.50", "13310.00", "9.00", "9.00", "0.00"),
                        item("12x74.7 MM MS Shafting", "9988", "1010.0", "5.50", "5555.00", "9.00", "9.00", "0.00"),
                        item("12x74.7 MM MS Shafting Taping5/16 UNC 45 MM", "9988", "900.0", "2.00", "1800.00", "9.00", "9.00", "0.00")
                ))
                .build();

        when(invoiceService.findDetailOrThrow(101L)).thenReturn(invoice);

        byte[] pdfBytes = pdfService.generateInvoicePdf(101L);
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        Files.write(Path.of("target/test-ar-engineering.pdf"), pdfBytes);

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains(
                    "GST TAX INVOICE",
                    "(Rule 7 / Section 31 of GST)",
                    "A.R. ENGINEERING",
                    "WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS",
                    "Gala No. A-9, Deewan & Shah Industrial Estate No. 2A, Navghar, Vasai (East) 401208",
                    "arengineering7387@gmail.com",
                    "27BRJPP0821M1ZH",
                    "IMS-2026-0101",
                    "2026-11-15",
                    "10,11,13,14,15",
                    "47985.90",
                    "CGST (9.0%)",
                    "SGST (9.0%)",
                    "56623.36",
                    "Bassein Catholic Co-operative Bank Ltd.",
                    "Vasai (W)",
                    "502000000017990",
                    "BACB0000006",
                    "Interest @24% p.a.",
                    "Subject to Mumbai Jurisdiction.",
                    "For A.R. ENGINEERING"
            );
        }
    }

    @Test
    @DisplayName("Generates IGST for inter-state A.R. ENGINEERING invoice and keeps original template for other customers")
    void interStateAndStandardTemplatePreserved() throws Exception {
        InvoiceService invoiceService = mock(InvoiceService.class);
        SettingsService settingsService = mock(SettingsService.class);
        ArEngineeringPdfTemplate arTemplate = new ArEngineeringPdfTemplate();
        PdfInvoiceService pdfService = new PdfInvoiceService(invoiceService, settingsService, arTemplate);
        ReflectionTestUtils.setField(pdfService, "arEngineeringCustomerId", "42");
        ReflectionTestUtils.setField(pdfService, "arEngineeringGstin", "27BRJPP0821M1ZH");

        // Inter-state A.R. ENGINEERING -> IGST
        Customer arCust = Customer.builder().id(42L).name("A.R. ENGINEERING")
                .address("MIDC").city("Surat").state("Gujarat").gstin("24BRJPP0821M1ZH").build();
        Invoice igstInv = Invoice.builder()
                .id(102L).invoiceNumber("IMS-2026-0102").customer(arCust)
                .sellerState("Maharashtra").placeOfSupply("Gujarat").gstType(GstType.INTER_STATE)
                .invoiceDate(LocalDate.of(2026, 12, 1)).dueDate(LocalDate.of(2026, 12, 31))
                .status(InvoiceStatus.UNPAID)
                .taxableAmount(new BigDecimal("1000.00"))
                .cgstAmount(BigDecimal.ZERO).sgstAmount(BigDecimal.ZERO)
                .igstAmount(new BigDecimal("180.00")).totalTax(new BigDecimal("180.00"))
                .grandTotal(new BigDecimal("1180.00"))
                .paidAmount(BigDecimal.ZERO).balanceAmount(new BigDecimal("1180.00"))
                .items(List.of(item("Machining Work", "9988", "2.0", "500.00", "1000.00", "0.00", "0.00", "18.00")))
                .build();
        when(invoiceService.findDetailOrThrow(102L)).thenReturn(igstInv);

        byte[] igstPdf = pdfService.generateInvoicePdf(102L);
        try (PdfReader reader = new PdfReader(igstPdf)) {
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains("IGST (18.0%)", "1180.00", "Bassein Catholic Co-operative Bank Ltd.");
            assertThat(text).doesNotContain("CGST");
        }

        // Standard customer -> original template
        Customer other = Customer.builder().id(7L).name("Sahyadri Infotech Pvt. Ltd.")
                .address("12, Nariman Point").city("Mumbai").state("Maharashtra")
                .mobile("9820112233").gstin("27AADCS1234F1Z5").build();
        Invoice stdInv = Invoice.builder()
                .id(103L).invoiceNumber("IMS-2026-0103").customer(other)
                .sellerState("Maharashtra").placeOfSupply("Maharashtra").gstType(GstType.INTRA_STATE)
                .invoiceDate(LocalDate.of(2026, 12, 1)).dueDate(LocalDate.of(2026, 12, 16))
                .status(InvoiceStatus.UNPAID)
                .subtotal(new BigDecimal("1000.00")).totalDiscount(BigDecimal.ZERO)
                .taxableAmount(new BigDecimal("1000.00"))
                .cgstAmount(new BigDecimal("90.00")).sgstAmount(new BigDecimal("90.00"))
                .igstAmount(BigDecimal.ZERO).totalTax(new BigDecimal("180.00"))
                .grandTotal(new BigDecimal("1180.00"))
                .paidAmount(BigDecimal.ZERO).balanceAmount(new BigDecimal("1180.00"))
                .items(List.of(item("Cloud Hosting", "998315", "1", "1000.00", "1000.00", "9.00", "9.00", "0.00")))
                .build();
        BusinessSettings settings = BusinessSettings.builder()
                .id(1L).companyName("Apex Digital Solutions Pvt. Ltd.")
                .address("402 Tech Park").city("Mumbai").state("Maharashtra").pincode("400069")
                .gstin("27AABCU9603R1ZM").bankName("State Bank of India")
                .bankAccountNo("0000123456789012").bankIfsc("SBIN0000300").build();
        when(invoiceService.findDetailOrThrow(103L)).thenReturn(stdInv);
        when(settingsService.getEntity()).thenReturn(settings);

        byte[] stdPdf = pdfService.generateInvoicePdf(103L);
        Files.write(Path.of("target/test-standard-customer.pdf"), stdPdf);
        try (PdfReader reader = new PdfReader(stdPdf)) {
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains("Apex Digital Solutions Pvt. Ltd.", "BILL TO", "State Bank of India", "Authorized Signatory");
            assertThat(text).doesNotContain("Bassein Catholic Co-operative Bank", "For A.R. ENGINEERING");
        }
    }

    private InvoiceItem item(String name, String hsn, String qty, String rate, String taxable,
                             String cgstRate, String sgstRate, String igstRate) {
        return InvoiceItem.builder()
                .productName(name).hsnSacCode(hsn)
                .quantity(new BigDecimal(qty)).unitPrice(new BigDecimal(rate))
                .taxableAmount(new BigDecimal(taxable))
                .cgstRate(new BigDecimal(cgstRate)).sgstRate(new BigDecimal(sgstRate)).igstRate(new BigDecimal(igstRate))
                .gstRate(new BigDecimal(cgstRate).add(new BigDecimal(sgstRate)).add(new BigDecimal(igstRate)))
                .cgstAmount(BigDecimal.ZERO).sgstAmount(BigDecimal.ZERO).igstAmount(BigDecimal.ZERO)
                .lineTotal(new BigDecimal(taxable))
                .build();
    }
}
