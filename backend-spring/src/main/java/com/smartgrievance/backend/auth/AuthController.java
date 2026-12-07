package com.smartgrievance.backend.auth;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth", "/api/auth"})
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendOtp(
            @Valid @RequestBody AuthDtos.SendOtpRequest request,
            HttpServletRequest httpReq
    ) {
        Map<String, Object> data = authService.sendOtp(request.phoneNumber().trim());
        return ResponseEntity.ok(ApiResponse.success(
                data, "OTP sent successfully via SMS gateway", httpReq.getRequestURI()
        ));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyOtp(
            @Valid @RequestBody AuthDtos.VerifyOtpRequest request,
            HttpServletRequest httpReq
    ) {
        Map<String, Object> data = authService.verifyOtp(
                request.phoneNumber().trim(),
                request.otp().trim(),
                httpReq.getRemoteAddr()
        );
        return ResponseEntity.ok(ApiResponse.success(
                data, "Authentication successful", httpReq.getRequestURI()
        ));
    }

    @PostMapping("/switch-role")
    public ResponseEntity<ApiResponse<Map<String, Object>>> switchRole(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AuthDtos.SwitchRoleRequest request,
            HttpServletRequest httpReq
    ) {
        Map<String, Object> data = authService.switchRole(principal, request.role().trim());
        return ResponseEntity.ok(ApiResponse.success(
                data, "Switched active role to " + request.role().trim(), httpReq.getRequestURI()
        ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<Map<String, Object>>> refresh(
            @Valid @RequestBody AuthDtos.RefreshTokenRequest request,
            HttpServletRequest httpReq
    ) {
        Map<String, Object> data = authService.refreshAccessToken(request.refreshToken().trim());
        return ResponseEntity.ok(ApiResponse.success(
                data, "Token refreshed successfully", httpReq.getRequestURI()
        ));
    }
}
