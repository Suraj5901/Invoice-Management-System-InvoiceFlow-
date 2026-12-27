package com.ims.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record AuthResponse(
            String token,
            String tokenType,
            long expiresInMs,
            UserResponse user
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 6, max = 100, message = "New password must be at least 6 characters")
            String newPassword
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "New password is required")
            @Size(min = 6, max = 100, message = "New password must be at least 6 characters")
            String newPassword
    ) {}

    public record UserCreateRequest(
            Long businessId, // Used ONLY by SUPER_ADMIN; ignored/validated for BUSINESS_ADMIN
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 50, message = "Username must be 3 to 50 characters")
            String username,
            @NotBlank(message = "Full name is required")
            @Size(max = 120) String fullName,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,
            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,
            @NotEmpty(message = "At least one role is required")
            Set<String> roles,
            Boolean active
    ) {}

    public record UserUpdateRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120) String fullName,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String newPassword,
            @NotEmpty(message = "At least one role is required")
            Set<String> roles,
            Boolean active
    ) {}

    public record UserResponse(
            Long id,
            String username,
            String fullName,
            String email,
            Boolean active,
            Long businessId,
            String businessName,
            Set<String> roles,
            LocalDateTime createdAt
    ) {}
}
