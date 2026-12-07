package com.smartgrievance.backend.auth;

import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {}

    public record SendOtpRequest(@NotBlank(message = "Phone number is required") String phoneNumber) {}

    public record VerifyOtpRequest(
            @NotBlank(message = "Phone number is required") String phoneNumber,
            @NotBlank(message = "OTP is required") String otp
    ) {}

    public record SwitchRoleRequest(@NotBlank(message = "Target role is required") String role) {}

    public record RefreshTokenRequest(@NotBlank(message = "Refresh token required") String refreshToken) {}
}
