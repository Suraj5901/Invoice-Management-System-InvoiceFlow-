package com.ims.dto;

import com.ims.entity.GstType;
import com.ims.entity.InvoiceStatus;
import com.ims.entity.InvoiceTemplateType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class InvoiceDtos {
    private InvoiceDtos() {}

    public record InvoiceItemRequest(
            Long productId,
            @NotBlank(message = "Product description/name is required")
            @Size(max = 150) String productName,
            @Size(max = 50) String productCode,
            @Size(max = 20) String hsnSacCode,
            @NotNull(message = "Quantity is required")
            @DecimalMin(value = "0.01", message = "Quantity must be greater than zero")
            BigDecimal quantity,
            @NotNull(message = "Unit price is required")
            @DecimalMin(value = "0.00", message = "Unit price cannot be negative")
            BigDecimal unitPrice,
            @DecimalMin(value = "0.00", message = "Discount cannot be negative")
            @DecimalMax(value = "100.00", message = "Discount cannot exceed 100%")
            BigDecimal discountPercent,
            @NotNull(message = "GST rate is required")
            @DecimalMin(value = "0.00", message = "GST rate cannot be negative")
            @DecimalMax(value = "28.00", message = "GST rate cannot exceed 28%")
            BigDecimal gstRate
    ) {}

    public record InvoiceRequest(
            Long businessId, // Strictly validated; ignored/rejected for non-SUPER_ADMIN mismatch
            @NotNull(message = "Customer is required") Long customerId,
            @NotNull(message = "Invoice date is required") LocalDate invoiceDate,
            @NotNull(message = "Due date is required") LocalDate dueDate,
            boolean saveAsDraft,
            @Size(max = 120) String challanNo,
            InvoiceTemplateType invoiceTemplate,
            @Size(max = 2000) String notes,
            @NotEmpty(message = "Invoice must contain at least one item")
            @Valid List<InvoiceItemRequest> items
    ) {}

    public record InvoiceItemResponse(
            Long id,
            Long productId,
            String productName,
            String productCode,
            String hsnSacCode,
            BigDecimal quantity,
            BigDecimal unitPrice,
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
            BigDecimal lineTotal
    ) {}

    public record InvoiceSummaryResponse(
            Long id,
            Long businessId,
            String businessName,
            String invoiceNumber,
            Long customerId,
            String customerName,
            String customerGstin,
            String customerState,
            GstType gstType,
            InvoiceTemplateType invoiceTemplate,
            LocalDate invoiceDate,
            LocalDate dueDate,
            InvoiceStatus status,
            String paymentStatus,
            BigDecimal taxableAmount,
            BigDecimal totalTax,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal balanceAmount,
            String createdByName,
            LocalDateTime createdAt
    ) {}

    public record InvoiceDetailResponse(
            Long id,
            Long businessId,
            String businessName,
            String invoiceNumber,
            String challanNo,
            InvoiceTemplateType invoiceTemplate,
            Long customerId,
            String customerName,
            String customerEmail,
            String customerMobile,
            String customerAddress,
            String customerCity,
            String customerState,
            String customerPincode,
            String customerGstin,
            // Immutable seller snapshot at invoice time
            String sellerName,
            String sellerLegalName,
            String sellerGstin,
            String sellerAddress,
            String sellerCity,
            String sellerState,
            String sellerPincode,
            String sellerEmail,
            String sellerPhone,
            String sellerBankName,
            String sellerBankBranch,
            String sellerBankAccountNo,
            String sellerBankIfsc,
            String sellerTerms,
            String placeOfSupply,
            GstType gstType,
            LocalDate invoiceDate,
            LocalDate dueDate,
            InvoiceStatus status,
            String paymentStatus,
            BigDecimal subtotal,
            BigDecimal totalDiscount,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalTax,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal balanceAmount,
            String notes,
            String createdByName,
            List<InvoiceItemResponse> items,
            List<PaymentDtos.PaymentResponse> payments,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record InvoicePreviewRequest(
            @NotNull Long customerId,
            @NotEmpty @Valid List<InvoiceItemRequest> items
    ) {}

    public record InvoiceTaxPreviewResponse(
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
            List<InvoiceItemResponse> items
    ) {}
}
