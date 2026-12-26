package com.ims.service;

import com.ims.dto.InvoiceDtos;
import com.ims.entity.GstType;
import com.ims.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class GstCalculatorServiceTest {

    private final GstCalculatorService gst = new GstCalculatorService();

    @Test
    @DisplayName("Intra-state Rs. 1,000 at 18% GST yields CGST 90, SGST 90, IGST 0, Total 1,180")
    void intraStateExample() {
        var line = gst.calculateLine(
                new BigDecimal("1"),
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                new BigDecimal("18.00"),
                GstType.INTRA_STATE
        );

        assertThat(line.taxableAmount()).isEqualByComparingTo("1000.00");
        assertThat(line.cgstRate()).isEqualByComparingTo("9.00");
        assertThat(line.cgstAmount()).isEqualByComparingTo("90.00");
        assertThat(line.sgstRate()).isEqualByComparingTo("9.00");
        assertThat(line.sgstAmount()).isEqualByComparingTo("90.00");
        assertThat(line.igstRate()).isEqualByComparingTo("0.00");
        assertThat(line.igstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.totalTax()).isEqualByComparingTo("180.00");
        assertThat(line.lineTotal()).isEqualByComparingTo("1180.00");
    }

    @Test
    @DisplayName("Inter-state Rs. 1,000 at 18% GST yields IGST 180, CGST 0, SGST 0, Total 1,180")
    void interStateExample() {
        var line = gst.calculateLine(
                new BigDecimal("1"),
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                new BigDecimal("18.00"),
                GstType.INTER_STATE
        );

        assertThat(line.taxableAmount()).isEqualByComparingTo("1000.00");
        assertThat(line.cgstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.sgstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.igstRate()).isEqualByComparingTo("18.00");
        assertThat(line.igstAmount()).isEqualByComparingTo("180.00");
        assertThat(line.totalTax()).isEqualByComparingTo("180.00");
        assertThat(line.lineTotal()).isEqualByComparingTo("1180.00");
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0.00, 0.00, 1000.00",
            "5, 25.00, 25.00, 1050.00",
            "12, 60.00, 60.00, 1120.00",
            "18, 90.00, 90.00, 1180.00",
            "28, 140.00, 140.00, 1280.00"
    })
    @DisplayName("Intra-state GST slabs 0%, 5%, 12%, 18%, 28% calculate accurately with zero IGST")
    void multipleRatesIntraState(String rate, String expectedCgst, String expectedSgst, String expectedTotal) {
        var line = gst.calculateLine(
                BigDecimal.ONE, new BigDecimal("1000"), BigDecimal.ZERO,
                new BigDecimal(rate), GstType.INTRA_STATE
        );
        assertThat(line.cgstAmount()).isEqualByComparingTo(expectedCgst);
        assertThat(line.sgstAmount()).isEqualByComparingTo(expectedSgst);
        assertThat(line.igstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.lineTotal()).isEqualByComparingTo(expectedTotal);
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0.00, 1000.00",
            "5, 50.00, 1050.00",
            "12, 120.00, 1120.00",
            "18, 180.00, 1180.00",
            "28, 280.00, 1280.00"
    })
    @DisplayName("Inter-state GST slabs 0%, 5%, 12%, 18%, 28% calculate accurately with zero CGST/SGST")
    void multipleRatesInterState(String rate, String expectedIgst, String expectedTotal) {
        var line = gst.calculateLine(
                BigDecimal.ONE, new BigDecimal("1000"), BigDecimal.ZERO,
                new BigDecimal(rate), GstType.INTER_STATE
        );
        assertThat(line.cgstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.sgstAmount()).isEqualByComparingTo("0.00");
        assertThat(line.igstAmount()).isEqualByComparingTo(expectedIgst);
        assertThat(line.lineTotal()).isEqualByComparingTo(expectedTotal);
    }

    @Test
    @DisplayName("Odd paisa rounding keeps CGST + SGST strictly equal to total tax")
    void oddPaisaRounding() {
        var line = gst.calculateLine(
                new BigDecimal("1"), new BigDecimal("333.33"), BigDecimal.ZERO,
                new BigDecimal("5.00"), GstType.INTRA_STATE
        );
        assertThat(line.cgstAmount().add(line.sgstAmount())).isEqualByComparingTo(line.totalTax());
        assertThat(line.taxableAmount().add(line.totalTax())).isEqualByComparingTo(line.lineTotal());
    }

    @Test
    @DisplayName("Discount is deducted before calculating GST")
    void discountAppliedBeforeGst() {
        var line = gst.calculateLine(
                new BigDecimal("2"), new BigDecimal("1000.00"), new BigDecimal("10.00"),
                new BigDecimal("18.00"), GstType.INTER_STATE
        );
        assertThat(line.grossAmount()).isEqualByComparingTo("2000.00");
        assertThat(line.discountAmount()).isEqualByComparingTo("200.00");
        assertThat(line.taxableAmount()).isEqualByComparingTo("1800.00");
        assertThat(line.igstAmount()).isEqualByComparingTo("324.00");
        assertThat(line.lineTotal()).isEqualByComparingTo("2124.00");
    }

    @Test
    @DisplayName("State comparison ignores case and extra whitespace")
    void stateDeterminationNormalization() {
        assertThat(gst.determineGstType("Maharashtra", "  maharashtra ")).isEqualTo(GstType.INTRA_STATE);
        assertThat(gst.determineGstType("Maharashtra", "Karnataka")).isEqualTo(GstType.INTER_STATE);
    }

    @Test
    @DisplayName("Multi-item invoice aggregates totals cleanly")
    void multiItemInvoiceTotals() {
        var items = List.of(
                new InvoiceDtos.InvoiceItemRequest(1L, "Service A", "A", "9983",
                        new BigDecimal("1"), new BigDecimal("1000"), BigDecimal.ZERO, new BigDecimal("18")),
                new InvoiceDtos.InvoiceItemRequest(2L, "Product B", "B", "4820",
                        new BigDecimal("2"), new BigDecimal("500"), new BigDecimal("10"), new BigDecimal("12"))
        );

        var res = gst.calculateInvoice("Maharashtra", "Maharashtra", items);
        assertThat(res.gstType()).isEqualTo(GstType.INTRA_STATE);
        assertThat(res.subtotal()).isEqualByComparingTo("2000.00");
        assertThat(res.totalDiscount()).isEqualByComparingTo("100.00");
        assertThat(res.taxableAmount()).isEqualByComparingTo("1900.00");
        assertThat(res.cgstAmount()).isEqualByComparingTo("144.00"); // 90 + 54
        assertThat(res.sgstAmount()).isEqualByComparingTo("144.00");
        assertThat(res.igstAmount()).isEqualByComparingTo("0.00");
        assertThat(res.totalTax()).isEqualByComparingTo("288.00");
        assertThat(res.grandTotal()).isEqualByComparingTo("2188.00");
    }

    @Test
    @DisplayName("Rejects invalid quantity, negative price, and out-of-range GST rates")
    void validationGuards() {
        assertThatThrownBy(() -> gst.calculateLine(
                BigDecimal.ZERO, BigDecimal.TEN, BigDecimal.ZERO, new BigDecimal("18"), GstType.INTRA_STATE))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> gst.calculateLine(
                BigDecimal.ONE, new BigDecimal("-5"), BigDecimal.ZERO, new BigDecimal("18"), GstType.INTRA_STATE))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> gst.calculateLine(
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, new BigDecimal("35"), GstType.INTRA_STATE))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> gst.determineGstType("", "Maharashtra"))
                .isInstanceOf(BadRequestException.class);
    }
}
