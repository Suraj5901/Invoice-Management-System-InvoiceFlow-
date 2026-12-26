package com.ims.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ProductDtos {
    private ProductDtos() {}

    public record ProductRequest(
            @NotBlank(message = "Product name is required")
            @Size(max = 150) String name,
            @NotBlank(message = "Product code is required")
            @Size(max = 50) String productCode,
            @Size(max = 20) String hsnSacCode,
            @Size(max = 500) String description,
            @NotNull(message = "Unit price is required")
            @DecimalMin(value = "0.01", message = "Unit price must be greater than zero")
            BigDecimal unitPrice,
            @NotNull(message = "GST rate is required")
            @DecimalMin(value = "0.00", message = "GST rate cannot be negative")
            @DecimalMax(value = "28.00", message = "GST rate cannot exceed 28%")
            BigDecimal gstRate,
            @NotBlank(message = "Unit is required")
            @Size(max = 30) String unit,
            Boolean active
    ) {}

    public record ProductResponse(
            Long id,
            String name,
            String productCode,
            String hsnSacCode,
            String description,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            String unit,
            Boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}
