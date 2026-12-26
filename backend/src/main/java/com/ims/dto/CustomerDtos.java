package com.ims.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CustomerDtos {
    private CustomerDtos() {}

    public record CustomerRequest(
            @NotBlank(message = "Customer name is required")
            @Size(max = 150) String name,
            @Email(message = "Enter a valid email address")
            @Size(max = 120) String email,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid mobile number")
            String mobile,
            @NotBlank(message = "Address is required")
            @Size(max = 300) String address,
            @NotBlank(message = "City is required")
            @Size(max = 100) String city,
            @NotBlank(message = "State is required")
            @Size(max = 100) String state,
            @Size(max = 15) String pincode,
            @Pattern(regexp = "^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$",
                    message = "Invalid GSTIN format (15 characters, e.g. 27AABCU9603R1ZM)")
            String gstin,
            Boolean active
    ) {}

    public record CustomerResponse(
            Long id,
            String name,
            String email,
            String mobile,
            String address,
            String city,
            String state,
            String pincode,
            String gstin,
            Boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}
