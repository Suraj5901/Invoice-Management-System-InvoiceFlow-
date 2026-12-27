package com.ims.service;

import com.ims.entity.*;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArEngineeringPdfTemplateTest {

    private final InvoiceTemplateRegistry registry = new InvoiceTemplateRegistry(
            List.of(new ProfessionalBlueTemplate(), new ArEngineeringPdfTemplate())
    );

    @Test
    @DisplayName("Seller-based registry renders A.R. ENGINEERING classic 1-page PDF with buyer Mala Industries")
    void rendersArEngineeringClassicFromSellerSnapshot() throws Exception {
        Business seller = Business.builder()
                .id(2L)
                .name("A.R. ENGINEERING")
                .legalName("WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS")
                .gstin("27BRJPP0821M1ZH")
                .address("Gala No. A-9, Deewan & Shah Industrial Estate No. 2A, Navghar, Vasai (East)")
                .city("Vasai (East)").state("Maharashtra").pincode("401208")
                .email("arengineering7387@gmail.com")
                .bankName("Bassein Catholic Co-operative Bank Ltd.").bankBranch("Vasai (W)")
                .bankAccountNo("502000000017990").bankIfsc("BACB0000006")
                .defaultInvoiceTemplate(InvoiceTemplateType.AR_ENGINEERING_CLASSIC)
                .build();

        Customer buyer = Customer.builder()
                .id(10L).business(seller).name("Mala Industries")
                .address("Navghar Road Vasai (East)").city("Vasai").state("Maharashtra")
                .mobile("9820112233").gstin("27AACPC2846A1ZD").build();

        Invoice invoice = Invoice.builder()
                .id(101L).business(seller).invoiceNumber("ARE-2026-0001")
                .invoiceTemplate(InvoiceTemplateType.AR_ENGINEERING_CLASSIC)
                .challanNo("10,11,13,14,15")
                .sellerName(seller.getName()).sellerLegalName(seller.getLegalName())
                .sellerGstin(seller.getGstin()).sellerAddress(seller.getAddress())
                .sellerCity(seller.getCity()).sellerState(seller.getState()).sellerPincode(seller.getPincode())
                .sellerEmail(seller.getEmail())
                .sellerBankName(seller.getBankName()).sellerBankBranch(seller.getBankBranch())
                .sellerBankAccountNo(seller.getBankAccountNo()).sellerBankIfsc(seller.getBankIfsc())
                .customer(buyer).placeOfSupply("Maharashtra").gstType(GstType.INTRA_STATE)
                .invoiceDate(LocalDate.of(2026, 11, 15)).dueDate(LocalDate.of(2026, 12, 15))
                .status(InvoiceStatus.UNPAID)
                .subtotal(new BigDecimal("47985.90")).totalDiscount(BigDecimal.ZERO)
                .taxableAmount(new BigDecimal("47985.90"))
                .cgstAmount(new BigDecimal("4318.73")).sgstAmount(new BigDecimal("4318.73"))
                .igstAmount(BigDecimal.ZERO).totalTax(new BigDecimal("8637.46"))
                .grandTotal(new BigDecimal("56623.36"))
                .paidAmount(BigDecimal.ZERO).balanceAmount(new BigDecimal("56623.36"))
                .items(List.of(
                        item("20x165 MM MS shafting M12", "9988", "643.0", "7.00", "4501.00", "9.00", "9.00", "0.00"),
                        item("10.7x108 MM MS Rubber", "9988", "9297.0", "1.00", "9297.00", "9.00", "9.00", "0.00")
                )).build();

        // Even if the seller later changes its business name/template, historical snapshot MUST win!
        seller.setName("RENAMED COMPANY");
        seller.setDefaultInvoiceTemplate(InvoiceTemplateType.PROFESSIONAL_BLUE);

        byte[] pdfBytes = registry.render(invoice);
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains(
                    "GST TAX INVOICE", "(Rule 7 / Section 31 of GST)",
                    "A.R. ENGINEERING", "27BRJPP0821M1ZH",
                    "Mala Industries", "ARE-2026-0001", "10,11,13,14,15",
                    "CGST (9.0%)", "SGST (9.0%)", "56623.36",
                    "Bassein Catholic Co-operative Bank Ltd.", "BACB0000006",
                    "Subject to Mumbai Jurisdiction.", "For A.R. ENGINEERING"
            );
            assertThat(text).doesNotContain("RENAMED COMPANY");
        }
    }

    @Test
    @DisplayName("Seller-based registry renders Professional Blue template for Apex Digital Solutions")
    void rendersProfessionalBlueTemplate() throws Exception {
        Business apex = Business.builder()
                .id(1L).name("Apex Digital Solutions Pvt. Ltd.")
                .address("402 Tech Park").city("Mumbai").state("Maharashtra").pincode("400069")
                .gstin("27AABCU9603R1ZM").bankName("State Bank of India")
                .bankAccountNo("0000123456789012").bankIfsc("SBIN0000300")
                .defaultInvoiceTemplate(InvoiceTemplateType.PROFESSIONAL_BLUE).build();
        Customer buyer = Customer.builder().id(20L).business(apex).name("Sahyadri Infotech")
                .address("Nariman Point").city("Mumbai").state("Maharashtra").mobile("9820112233").build();
        Invoice inv = Invoice.builder()
                .id(102L).business(apex).invoiceNumber("IMS-2026-0001")
                .invoiceTemplate(InvoiceTemplateType.PROFESSIONAL_BLUE)
                .sellerName(apex.getName()).sellerAddress(apex.getAddress()).sellerCity(apex.getCity())
                .sellerState(apex.getState()).sellerPincode(apex.getPincode()).sellerGstin(apex.getGstin())
                .sellerBankName(apex.getBankName()).sellerBankAccountNo(apex.getBankAccountNo()).sellerBankIfsc(apex.getBankIfsc())
                .customer(buyer).placeOfSupply("Maharashtra").gstType(GstType.INTRA_STATE)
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

        byte[] pdf = registry.render(inv);
        try (PdfReader reader = new PdfReader(pdf)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains("Apex Digital Solutions Pvt. Ltd.", "BILL TO", "State Bank of India", "Authorized Signatory");
            assertThat(text).doesNotContain("Bassein Catholic Co-operative Bank");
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
