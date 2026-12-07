package com.smartgrievance.backend.auth;

import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.config.SecurityConfig;
import com.smartgrievance.backend.model.AuditLogDocument;
import com.smartgrievance.backend.model.UserDocument;
import com.smartgrievance.backend.repository.AuditLogRepository;
import com.smartgrievance.backend.repository.UserRepository;
import com.smartgrievance.backend.security.JwtAuthenticationFilter;
import com.smartgrievance.backend.security.JwtService;
import com.smartgrievance.backend.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({AuthService.class, SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@EnableConfigurationProperties(AppProperties.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuditLogRepository auditLogRepository;

    @Test
    void invalidOtpReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"+919876543210\",\"otp\":\"000000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid or expired OTP"));
    }

    @Test
    void sendAndVerifyOtpReturnsTokensAndUser() throws Exception {
        UserDocument citizen = new UserDocument();
        citizen.setId("usr-cit-001");
        citizen.setPhoneNumber("+919876543210");
        citizen.setFullName("Taba Tadar");
        citizen.setDistrict("Papum Pare");
        citizen.setPrimaryRole("CITIZEN");
        citizen.setRoles(List.of("CITIZEN"));

        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(citizen));
        when(auditLogRepository.save(any(AuditLogDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/v1/auth/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"+919876543210\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.simulatedOtp").value("123456"));

        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"+919876543210\",\"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.primaryRole").value("CITIZEN"));
    }

    @Test
    void switchRoleRejectsUnauthorizedRole() throws Exception {
        UserDocument citizen = new UserDocument();
        citizen.setId("usr-cit-001");
        citizen.setPhoneNumber("+919876543210");
        citizen.setPrimaryRole("CITIZEN");
        citizen.setRoles(List.of("CITIZEN"));

        when(userRepository.findById("usr-cit-001")).thenReturn(Optional.of(citizen));

        String token = jwtService.generateAccessToken(new UserPrincipal(
                "usr-cit-001", "+919876543210", "CITIZEN", List.of("CITIZEN"), null, null, "Papum Pare"
        ));

        mockMvc.perform(post("/api/v1/auth/switch-role")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"SENIOR_OFFICER\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }
}
