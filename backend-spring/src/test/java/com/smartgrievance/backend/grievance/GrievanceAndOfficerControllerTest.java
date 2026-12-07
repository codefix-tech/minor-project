package com.smartgrievance.backend.grievance;

import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.config.SecurityConfig;
import com.smartgrievance.backend.model.AuditLogDocument;
import com.smartgrievance.backend.model.CategoryDocument;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.model.NotificationDocument;
import com.smartgrievance.backend.notification.NotificationService;
import com.smartgrievance.backend.officer.OfficerController;
import com.smartgrievance.backend.officer.OfficerService;
import com.smartgrievance.backend.repository.AuditLogRepository;
import com.smartgrievance.backend.repository.CategoryRepository;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({GrievanceController.class, OfficerController.class})
@Import({
        GrievanceService.class,
        OfficerService.class,
        NotificationService.class,
        SlaService.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class
})
@EnableConfigurationProperties(AppProperties.class)
class GrievanceAndOfficerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private GrievanceRepository grievanceRepository;

    @MockitoBean
    private CategoryRepository categoryRepository;

    @MockitoBean
    private AuditLogRepository auditLogRepository;

    @MockitoBean
    private NotificationRepository notificationRepository;

    @Test
    void citizenCanSubmitGrievanceAndIsBlockedFromOfficerQueue() throws Exception {
        String citizenToken = jwtService.generateAccessToken(new UserPrincipal(
                "usr-cit-001", "+919876543210", "CITIZEN", List.of("CITIZEN"), null, null, "Papum Pare"
        ));

        when(categoryRepository.findAll()).thenReturn(List.of(
                new CategoryDocument("cat-roads-1", "dept-roads", "potholes", "Potholes & Damaged Road Surface", "MEDIUM", 72)
        ));
        when(grievanceRepository.count()).thenReturn(1L);
        when(grievanceRepository.save(any(GrievanceDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(AuditLogDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationRepository.save(any(NotificationDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/v1/grievances")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId":"potholes",
                                  "category":"Roads",
                                  "title":"Collapsed culvert near Zero Point",
                                  "description":"Road culvert damaged after heavy rainfall",
                                  "locationAddress":"Zero Point, Itanagar",
                                  "latitude":27.1050,
                                  "longitude":93.6150,
                                  "priority":"HIGH"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.department_id").value("dept-roads"));

        mockMvc.perform(get("/api/v1/officer/grievances")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void citizenCannotReadAnotherCitizensGrievance() throws Exception {
        String otherCitizenToken = jwtService.generateAccessToken(new UserPrincipal(
                "usr-cit-999", "+919999999999", "CITIZEN", List.of("CITIZEN"), null, null, "Papum Pare"
        ));

        GrievanceDocument existing = new GrievanceDocument();
        existing.setId("grv-101");
        existing.setCitizenId("usr-cit-001");
        existing.setUserPhone("+919876543210");
        existing.setStatus("SUBMITTED");

        when(grievanceRepository.findById("grv-101")).thenReturn(Optional.of(existing));

        mockMvc.perform(get("/api/v1/grievances/grv-101")
                        .header("Authorization", "Bearer " + otherCitizenToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void officerStatusTransitionsAndIllegalTransitionReturnExpectedStatuses() throws Exception {
        String officerToken = jwtService.generateAccessToken(new UserPrincipal(
                "usr-off-001", "+919436000001", "DEPARTMENT_OFFICER",
                List.of("DEPARTMENT_OFFICER"), "dept-roads", "jur-itanagar-01", "Itanagar Capital Complex"
        ));

        GrievanceDocument grievance = new GrievanceDocument();
        grievance.setId("grv-101");
        grievance.setReferenceNumber("GRV-2026-0101");
        grievance.setCitizenId("usr-cit-001");
        grievance.setUserPhone("+919876543210");
        grievance.setDepartmentId("dept-roads");
        grievance.setStatus("SUBMITTED");
        grievance.setCreatedAt(Instant.now());

        when(grievanceRepository.findById("grv-101")).thenReturn(Optional.of(grievance));
        when(grievanceRepository.save(any(GrievanceDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(AuditLogDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationRepository.save(any(NotificationDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        // SUBMITTED -> IN_PROGRESS (200)
        mockMvc.perform(patch("/api/v1/officer/grievances/grv-101/status")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\",\"remarks\":\"Crew dispatched\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // IN_PROGRESS -> RESOLVED (200)
        mockMvc.perform(patch("/api/v1/officer/grievances/grv-101/status")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"remarks\":\"Repaired\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // RESOLVED -> SUBMITTED (422)
        mockMvc.perform(patch("/api/v1/officer/grievances/grv-101/status")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUBMITTED\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));
    }
}
