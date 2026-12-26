package com.ims.dto;

import com.ims.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record PaymentRequest(
            @NotNull(message = "Invoice is required") Long invoiceId,
            @NotNull(message = "Payment date is required") LocalDate paymentDate,
            @NotNull(message = "Payment amount is required")
            @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
            BigDecimal amount,
            @NotNull(message = "Payment method is required") PaymentMethod paymentMethod,
            @Size(max = 120) String transactionReference,
            @Size(max = 500) String notes
    ) {}

    public record PaymentResponse(
            Long id,
            Long invoiceId,
            String invoiceNumber,
            String customerName,
            LocalDate paymentDate,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            String transactionReference,
            String notes,
            String recordedByName,
            LocalDateTime createdAt
    ) {}
}
