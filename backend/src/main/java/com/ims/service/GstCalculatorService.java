package com.ims.service;

import com.ims.dto.InvoiceDtos;
import com.ims.entity.GstType;
import com.ims.entity.InvoiceItem;
import com.ims.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure BigDecimal Indian GST Calculation Engine.
 *
 * Rules:
 *  - Intra-state (seller state equals customer state, case-insensitive):
 *      Applies CGST = gstRate / 2 and SGST = gstRate / 2; IGST = 0.00.
 *  - Inter-state (seller state differs from customer state):
 *      Applies IGST = gstRate; CGST = 0.00 and SGST = 0.00.
 *  - Never applies IGST together with CGST/SGST on the same taxable amount.
 *  - All monetary values use scale 2 with RoundingMode.HALF_UP.
 */
@Service
public class GstCalculatorService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");

    public record CalculatedLine(
            BigDecimal grossAmount,
            BigDecimal discountPercent,
            BigDecimal discountAmount,
            BigDecimal taxableAmount,
            BigDecimal gstRate,
            BigDecimal cgstRate,
            BigDecimal cgstAmount,
            BigDecimal sgstRate,
            BigDecimal sgstAmount,
            BigDecimal igstRate,
            BigDecimal igstAmount,
            BigDecimal totalTax,
            BigDecimal lineTotal
    ) {}

    public record InvoiceCalculationResult(
            String sellerState,
            String placeOfSupply,
            GstType gstType,
            BigDecimal subtotal,
            BigDecimal totalDiscount,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalTax,
            BigDecimal grandTotal,
            List<CalculatedLine> lines
    ) {}

    public GstType determineGstType(String sellerState, String customerState) {
        if (sellerState == null || sellerState.isBlank()) {
            throw new BadRequestException("Seller state must be configured in Business Settings");
        }
        if (customerState == null || customerState.isBlank()) {
            throw new BadRequestException("Customer state is required for GST calculation");
        }
        return normalizeState(sellerState).equals(normalizeState(customerState))
                ? GstType.INTRA_STATE
                : GstType.INTER_STATE;
    }

    public CalculatedLine calculateLine(
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal discountPercent,
            BigDecimal gstRate,
            GstType gstType
    ) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Item quantity must be greater than zero");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Item unit price cannot be negative");
        }
        BigDecimal safeDiscountPct = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (safeDiscountPct.compareTo(BigDecimal.ZERO) < 0 || safeDiscountPct.compareTo(HUNDRED) > 0) {
            throw new BadRequestException("Discount percentage must be between 0 and 100");
        }
        BigDecimal safeGstRate = gstRate == null ? BigDecimal.ZERO : gstRate;
        if (safeGstRate.compareTo(BigDecimal.ZERO) < 0 || safeGstRate.compareTo(new BigDecimal("28")) > 0) {
            throw new BadRequestException("GST rate must be between 0% and 28%");
        }

        BigDecimal grossAmount = scale(quantity.multiply(unitPrice));
        BigDecimal discountAmount = scale(grossAmount.multiply(safeDiscountPct).divide(HUNDRED, 6, RoundingMode.HALF_UP));
        BigDecimal taxableAmount = scale(grossAmount.subtract(discountAmount));

        BigDecimal cgstRate = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sgstRate = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igstRate = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal cgstAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sgstAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igstAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalTax = scale(taxableAmount.multiply(safeGstRate).divide(HUNDRED, 6, RoundingMode.HALF_UP));

        if (gstType == GstType.INTRA_STATE) {
            BigDecimal halfRate = safeGstRate.divide(TWO, 2, RoundingMode.HALF_UP);
            cgstRate = halfRate;
            sgstRate = halfRate;
            // Split totalTax cleanly so CGST + SGST always equals totalTax with zero 1-paisa drift
            cgstAmount = scale(totalTax.divide(TWO, 6, RoundingMode.HALF_UP));
            sgstAmount = scale(totalTax.subtract(cgstAmount));
        } else {
            igstRate = safeGstRate.setScale(2, RoundingMode.HALF_UP);
            igstAmount = totalTax;
        }

        BigDecimal lineTotal = scale(taxableAmount.add(totalTax));

        return new CalculatedLine(
                grossAmount,
                safeDiscountPct.setScale(2, RoundingMode.HALF_UP),
                discountAmount,
                taxableAmount,
                safeGstRate.setScale(2, RoundingMode.HALF_UP),
                cgstRate,
                cgstAmount,
                sgstRate,
                sgstAmount,
                igstRate,
                igstAmount,
                totalTax,
                lineTotal
        );
    }

    public InvoiceCalculationResult calculateInvoice(
            String sellerState,
            String customerState,
            List<InvoiceDtos.InvoiceItemRequest> items
    ) {
        GstType gstType = determineGstType(sellerState, customerState);
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxableAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal cgstTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sgstTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igstTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalTax = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        List<CalculatedLine> lines = new ArrayList<>(items.size());
        for (InvoiceDtos.InvoiceItemRequest req : items) {
            CalculatedLine line = calculateLine(
                    req.quantity(),
                    req.unitPrice(),
                    req.discountPercent(),
                    req.gstRate(),
                    gstType
            );
            lines.add(line);
            subtotal = subtotal.add(line.grossAmount());
            totalDiscount = totalDiscount.add(line.discountAmount());
            taxableAmount = taxableAmount.add(line.taxableAmount());
            cgstTotal = cgstTotal.add(line.cgstAmount());
            sgstTotal = sgstTotal.add(line.sgstAmount());
            igstTotal = igstTotal.add(line.igstAmount());
            totalTax = totalTax.add(line.totalTax());
            grandTotal = grandTotal.add(line.lineTotal());
        }

        return new InvoiceCalculationResult(
                sellerState.trim(),
                customerState.trim(),
                gstType,
                scale(subtotal),
                scale(totalDiscount),
                scale(taxableAmount),
                scale(cgstTotal),
                scale(sgstTotal),
                scale(igstTotal),
                scale(totalTax),
                scale(grandTotal),
                lines
        );
    }

    public void applyLineCalculation(InvoiceItem item, CalculatedLine line) {
        item.setDiscountPercent(line.discountPercent());
        item.setDiscountAmount(line.discountAmount());
        item.setTaxableAmount(line.taxableAmount());
        item.setGstRate(line.gstRate());
        item.setCgstRate(line.cgstRate());
        item.setCgstAmount(line.cgstAmount());
        item.setSgstRate(line.sgstRate());
        item.setSgstAmount(line.sgstAmount());
        item.setIgstRate(line.igstRate());
        item.setIgstAmount(line.igstAmount());
        item.setLineTotal(line.lineTotal());
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeState(String state) {
        return state.trim().replaceAll("\\s+", " ").toLowerCase();
    }
}
