package com.ims.dto;

import com.ims.entity.InvoiceTemplateType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BusinessDtos {
    private BusinessDtos() {}

    public record BusinessCreateRequest(
            @NotBlank(message = "Business name is required")
            @Size(max = 150) String name,
            @Size(max = 200) String legalName,
            @Pattern(regexp = "^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$",
                    message = "Invalid GSTIN format")
            String gstin,
            @NotBlank(message = "Address is required")
            @Size(max = 300) String address,
            @NotBlank(message = "City is required")
            @Size(max = 100) String city,
            @NotBlank(message = "State is required")
            @Size(max = 100) String state,
            @Size(max = 15) String pincode,
            @Email(message = "Enter a valid email")
            @Size(max = 120) String email,
            @Size(max = 30) String phone,
            @Size(max = 150) String website,
            @Size(max = 500000, message = "Logo image is too large") String logoData,
            @Size(max = 120) String bankName,
            @Size(max = 120) String bankBranch,
            @Size(max = 50) String bankAccountNo,
            @Size(max = 20) String bankIfsc,
            @Size(max = 2000) String termsAndConditions,
            @DecimalMin("0.00") @DecimalMax("28.00") BigDecimal defaultGstRate,
            @Min(1) Integer defaultPaymentTermsDays,
            InvoiceTemplateType defaultInvoiceTemplate,
            @NotBlank(message = "Invoice prefix is required")
            @Size(max = 20) String invoicePrefix,
            Boolean active,
            // Optional initial BUSINESS_ADMIN created atomically with the business
            @NotBlank(message = "Admin username is required")
            @Size(min = 3, max = 50) String adminUsername,
            @NotBlank(message = "Admin full name is required")
            @Size(max = 120) String adminFullName,
            @NotBlank(message = "Admin email is required")
            @Email String adminEmail,
            @NotBlank(message = "Admin password is required")
            @Size(min = 6, max = 100) String adminPassword
    ) {}

    public record BusinessUpdateRequest(
            @NotBlank(message = "Business name is required")
            @Size(max = 150) String name,
            @Size(max = 200) String legalName,
            @Pattern(regexp = "^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$",
                    message = "Invalid GSTIN format")
            String gstin,
            @NotBlank(message = "Address is required")
            @Size(max = 300) String address,
            @NotBlank(message = "City is required")
            @Size(max = 100) String city,
            @NotBlank(message = "State is required")
            @Size(max = 100) String state,
            @Size(max = 15) String pincode,
            @Email(message = "Enter a valid email")
            @Size(max = 120) String email,
            @Size(max = 30) String phone,
            @Size(max = 150) String website,
            @Size(max = 500000, message = "Logo image is too large") String logoData,
            @Size(max = 120) String bankName,
            @Size(max = 120) String bankBranch,
            @Size(max = 50) String bankAccountNo,
            @Size(max = 20) String bankIfsc,
            @Size(max = 2000) String termsAndConditions,
            @DecimalMin("0.00") @DecimalMax("28.00") BigDecimal defaultGstRate,
            @Min(1) Integer defaultPaymentTermsDays,
            InvoiceTemplateType defaultInvoiceTemplate,
            @NotBlank(message = "Invoice prefix is required")
            @Size(max = 20) String invoicePrefix,
            Boolean active
    ) {}

    public record BusinessResponse(
            Long id,
            String name,
            String legalName,
            String gstin,
            String address,
            String city,
            String state,
            String pincode,
            String email,
            String phone,
            String website,
            String logoData,
            String bankName,
            String bankBranch,
            String bankAccountNo,
            String bankIfsc,
            String termsAndConditions,
            BigDecimal defaultGstRate,
            Integer defaultPaymentTermsDays,
            InvoiceTemplateType defaultInvoiceTemplate,
            String invoicePrefix,
            Integer nextInvoiceNumber,
            Boolean active,
            long invoiceCount,
            long userCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}
