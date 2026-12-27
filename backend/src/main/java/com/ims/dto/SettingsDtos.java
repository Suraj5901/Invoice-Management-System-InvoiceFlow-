package com.ims.dto;

import com.ims.entity.InvoiceTemplateType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class SettingsDtos {
    private SettingsDtos() {}

    public record BusinessSettingsRequest(
            @NotBlank(message = "Company name is required")
            @Size(max = 150) String companyName,
            @Size(max = 200) String legalName,
            @NotBlank(message = "Address is required")
            @Size(max = 300) String address,
            @NotBlank(message = "City is required")
            @Size(max = 100) String city,
            @NotBlank(message = "Seller state is required")
            @Size(max = 100) String state,
            @Size(max = 15) String pincode,
            @Size(max = 30) String phone,
            @Email(message = "Enter a valid email address")
            @Size(max = 120) String email,
            @Size(max = 150) String website,
            @Size(max = 500000) String logoData,
            @Pattern(regexp = "^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$",
                    message = "Invalid GSTIN format")
            String gstin,
            @NotBlank(message = "Invoice prefix is required")
            @Size(max = 20) String invoicePrefix,
            @DecimalMin("0.00") @DecimalMax("28.00") BigDecimal defaultGstRate,
            @NotNull @Min(1) Integer defaultPaymentTermsDays,
            InvoiceTemplateType defaultInvoiceTemplate,
            @Size(max = 120) String bankName,
            @Size(max = 120) String bankBranch,
            @Size(max = 50) String bankAccountNo,
            @Size(max = 20) String bankIfsc,
            @Size(max = 2000) String termsAndConditions
    ) {}

    public record BusinessSettingsResponse(
            Long id,
            String companyName,
            String legalName,
            String address,
            String city,
            String state,
            String pincode,
            String phone,
            String email,
            String website,
            String logoData,
            String gstin,
            String invoicePrefix,
            Integer nextInvoiceNumber,
            BigDecimal defaultGstRate,
            Integer defaultPaymentTermsDays,
            InvoiceTemplateType defaultInvoiceTemplate,
            String bankName,
            String bankBranch,
            String bankAccountNo,
            String bankIfsc,
            String termsAndConditions,
            LocalDateTime updatedAt
    ) {}
}
