package com.smartgrievance.backend.analytics;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.repository.GrievanceRepository;
import com.smartgrievance.backend.sla.SlaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SENIOR_OFFICER', 'ADMINISTRATOR')")
public class AnalyticsController {

    private final GrievanceRepository grievanceRepository;
    private final SlaService slaService;

    public AnalyticsController(GrievanceRepository grievanceRepository, SlaService slaService) {
        this.grievanceRepository = grievanceRepository;
        this.slaService = slaService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOverview(HttpServletRequest req) {
        List<GrievanceDocument> grievances = grievanceRepository.findAll();

        int totalCount = grievances.size();
        int resolvedCount = 0;
        int inProgressCount = 0;
        int submittedCount = 0;
        int breachedCount = 0;
        int warningCount = 0;

        Map<String, Integer> byDepartment = new LinkedHashMap<>();
        Map<String, Integer> byCategory = new LinkedHashMap<>();

        for (GrievanceDocument g : grievances) {
            String st = g.getStatus() != null ? g.getStatus().toUpperCase() : "";
            if ("RESOLVED".equals(st) || "CLOSED".equals(st)) {
                resolvedCount++;
            } else if ("IN_PROGRESS".equals(st) || "FIELD_INSPECTION".equals(st) || "RESOLUTION_PROPOSED".equals(st)) {
                inProgressCount++;
            } else {
                submittedCount++;
            }

            SlaService.SlaEvaluation sla = slaService.evaluateSlaStatus(g.getCreatedAt(), g.getSlaDeadline());
            if ("BREACHED".equals(sla.status())) breachedCount++;
            if ("WARNING".equals(sla.status())) warningCount++;

            String dept = g.getDepartmentId() != null ? g.getDepartmentId() : "OTHER";
            byDepartment.merge(dept, 1, Integer::sum);

            String cat = g.getCategory() != null ? g.getCategory() : "Other";
            byCategory.merge(cat, 1, Integer::sum);
        }

        int resolutionRate = totalCount > 0 ? Math.round((resolvedCount * 100.0f) / totalCount) : 0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalGrievances", totalCount);
        summary.put("resolved", resolvedCount);
        summary.put("inProgress", inProgressCount);
        summary.put("submitted", submittedCount);
        summary.put("breached", breachedCount);
        summary.put("approachingBreach", warningCount);
        summary.put("resolutionRatePercent", resolutionRate);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", summary);
        payload.put("byDepartment", byDepartment);
        payload.put("byCategory", byCategory);
        payload.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(ApiResponse.success(
                payload, "Civic analytics overview generated", req.getRequestURI()
        ));
    }
}
