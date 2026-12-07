package com.smartgrievance.backend.analytics;

import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.config.SecurityConfig;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.model.NotificationDocument;
import com.smartgrievance.backend.notification.NotificationController;
import com.smartgrievance.backend.repository.GrievanceRepository;
import com.smartgrievance.backend.repository.NotificationRepository;
import com.smartgrievance.backend.security.JwtAuthenticationFilter;
import com.smartgrievance.backend.security.JwtService;
import com.smartgrievance.backend.security.UserPrincipal;
import com.smartgrievance.backend.sla.SlaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({NotificationController.class, AnalyticsController.class})
@Import({SlaService.class, SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@EnableConfigurationProperties(AppProperties.class)
class NotificationAndAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private NotificationRepository notificationRepository;

    @MockitoBean
    private GrievanceRepository grievanceRepository;

    @Test
    void notificationsAreScopedToOwnerAndAnalyticsEnforcesRbac() throws Exception {
        String citizenToken = jwtService.generateAccessToken(new UserPrincipal(
                "usr-cit-001", "+919876543210", "CITIZEN", List.of("CITIZEN"), null, null, "Papum Pare"
        ));
        String seniorToken = jwtService.generateAccessToken(new UserPrincipal(
                "usr-snr-001", "+919436000003", "SENIOR_OFFICER", List.of("SENIOR_OFFICER"), null, "jur-itanagar-01", "Itanagar"
        ));

        NotificationDocument notif = new NotificationDocument();
        notif.setId("notif-1");
        notif.setUserId("usr-cit-001");
        notif.setUserPhone("+919876543210");
        notif.setTitle("Grievance Registered");
        notif.setRead(false);

        when(notificationRepository.findByUserIdOrUserPhoneOrderByCreatedAtDesc("usr-cit-001", "+919876543210"))
                .thenReturn(List.of(notif));
        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(notif));
        when(notificationRepository.save(any(NotificationDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("notif-1"));

        mockMvc.perform(patch("/api/v1/notifications/notif-1/read")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.is_read").value(true));

        // Citizen blocked from analytics
        mockMvc.perform(get("/api/v1/analytics/overview")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        // Senior officer allowed
        GrievanceDocument g = new GrievanceDocument();
        g.setId("grv-101");
        g.setDepartmentId("dept-roads");
        g.setCategory("Roads");
        g.setStatus("RESOLVED");
        g.setCreatedAt(Instant.now());
        g.setSlaDeadline(Instant.now().plusSeconds(3600));
        when(grievanceRepository.findAll()).thenReturn(List.of(g));

        mockMvc.perform(get("/api/v1/analytics/overview")
                        .header("Authorization", "Bearer " + seniorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.totalGrievances").value(1))
                .andExpect(jsonPath("$.data.summary.resolved").value(1));
    }
}
