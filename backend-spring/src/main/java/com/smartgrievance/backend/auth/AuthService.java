package com.smartgrievance.backend.auth;

import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.model.AuditLogDocument;
import com.smartgrievance.backend.model.UserDocument;
import com.smartgrievance.backend.repository.AuditLogRepository;
import com.smartgrievance.backend.repository.UserRepository;
import com.smartgrievance.backend.security.JwtService;
import com.smartgrievance.backend.security.UserPrincipal;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final long OTP_TTL_MILLIS = 10 * 60 * 1000L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final Map<String, OtpRecord> activeOtps = new ConcurrentHashMap<>();

    public AuthService(
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            JwtService jwtService,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    public Map<String, Object> sendOtp(String phoneNumber) {
        boolean isProd = "production".equalsIgnoreCase(properties.getEnv());
        String otp = isProd
                ? String.format("%06d", RANDOM.nextInt(1_000_000))
                : "123456";

        activeOtps.put(phoneNumber, new OtpRecord(otp, System.currentTimeMillis() + OTP_TTL_MILLIS));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("phoneNumber", phoneNumber);
        if (!isProd) {
            result.put("simulatedOtp", otp);
        }
        result.put("expiresInSeconds", 600);
        return result;
    }

    public Map<String, Object> verifyOtp(String phoneNumber, String otp, String ipAddress) {
        boolean isProd = "production".equalsIgnoreCase(properties.getEnv());
        OtpRecord record = activeOtps.get(phoneNumber);
        boolean matchesRecord = record != null
                && record.otp().equals(otp)
                && System.currentTimeMillis() < record.expiresAt();
        boolean demoFallback = !isProd && "123456".equals(otp);

        if (!matchesRecord && !demoFallback) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        }
        activeOtps.remove(phoneNumber);

        UserDocument user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseGet(() -> createCitizenUser(phoneNumber));

        String activeRole = user.getPrimaryRole() != null ? user.getPrimaryRole() : "CITIZEN";
        List<String> roles = user.getRoles() != null && !user.getRoles().isEmpty()
                ? user.getRoles()
                : List.of(activeRole);

        UserPrincipal principal = toPrincipal(user, activeRole, roles);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        auditLogRepository.save(new AuditLogDocument(
                user.getId(), activeRole, "USER_LOGIN_OTP_VERIFIED", "users", user.getId(), ipAddress
        ));

        Map<String, Object> userMap = new LinkedHashMap<>();
        userMap.put("id", user.getId());
        userMap.put("phoneNumber", user.getPhoneNumber());
        userMap.put("fullName", user.getFullName());
        userMap.put("email", user.getEmail());
        userMap.put("district", user.getDistrict());
        userMap.put("photoUrl", user.getPhotoUrl());
        userMap.put("primaryRole", activeRole);
        userMap.put("roles", roles);
        userMap.put("departmentId", user.getDepartmentId());
        userMap.put("jurisdictionId", user.getJurisdictionId());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", userMap);
        payload.put("accessToken", accessToken);
        payload.put("refreshToken", refreshToken);
        return payload;
    }

    public Map<String, Object> switchRole(UserPrincipal principal, String targetRole) {
        UserDocument user = userRepository.findById(principal.userId())
                .or(() -> userRepository.findByPhoneNumber(principal.phone()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        List<String> userRoles = user.getRoles() != null && !user.getRoles().isEmpty()
                ? user.getRoles()
                : List.of(user.getPrimaryRole());

        if (!userRoles.contains(targetRole) && !"ADMINISTRATOR".equals(user.getPrimaryRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized for role: " + targetRole);
        }

        String newAccessToken = jwtService.generateAccessToken(toPrincipal(user, targetRole, userRoles));
        return Map.of("activeRole", targetRole, "accessToken", newAccessToken);
    }

    public Map<String, Object> refreshAccessToken(String refreshToken) {
        final String userId;
        try {
            userId = jwtService.parseRefreshTokenSubject(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }

        UserDocument user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User session expired"));

        String activeRole = user.getPrimaryRole() != null ? user.getPrimaryRole() : "CITIZEN";
        List<String> roles = user.getRoles() != null && !user.getRoles().isEmpty()
                ? user.getRoles()
                : List.of(activeRole);

        String newAccessToken = jwtService.generateAccessToken(toPrincipal(user, activeRole, roles));
        return Map.of("accessToken", newAccessToken);
    }

    private UserDocument createCitizenUser(String phoneNumber) {
        UserDocument user = new UserDocument();
        user.setId("usr-" + UUID.randomUUID().toString().substring(0, 8));
        user.setPhoneNumber(phoneNumber);
        String suffix = phoneNumber.length() >= 4 ? phoneNumber.substring(phoneNumber.length() - 4) : phoneNumber;
        user.setFullName("Citizen " + suffix);
        user.setDistrict("Dehradun");
        user.setPrimaryRole("CITIZEN");
        user.setRoles(List.of("CITIZEN"));
        user.setCreatedAt(Instant.now());
        return userRepository.save(user);
    }

    private UserPrincipal toPrincipal(UserDocument user, String activeRole, List<String> roles) {
        return new UserPrincipal(
                user.getId(),
                user.getPhoneNumber(),
                activeRole,
                roles,
                user.getDepartmentId(),
                user.getJurisdictionId(),
                user.getDistrict()
        );
    }

    private record OtpRecord(String otp, long expiresAt) {}
}
