package com.smartgrievance.backend.officer;

import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.grievance.GrievanceService;
import com.smartgrievance.backend.model.AuditLogDocument;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.notification.NotificationService;
import com.smartgrievance.backend.repository.AuditLogRepository;
import com.smartgrievance.backend.repository.GrievanceRepository;
import com.smartgrievance.backend.security.UserPrincipal;
import com.smartgrievance.backend.sla.SlaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OfficerService {

    private static final Map<String, List<String>> ALLOWED_TRANSITIONS = Map.ofEntries(
            Map.entry("SUBMITTED", List.of("UNDER_REVIEW", "ASSIGNED", "IN_PROGRESS", "REJECTED")),
            Map.entry("UNDER_REVIEW", List.of("ASSIGNED", "IN_PROGRESS", "REJECTED")),
            Map.entry("ASSIGNED", List.of("IN_PROGRESS", "FIELD_INSPECTION", "REJECTED")),
            Map.entry("IN_PROGRESS", List.of("FIELD_INSPECTION", "RESOLUTION_PROPOSED", "RESOLVED")),
            Map.entry("FIELD_INSPECTION", List.of("IN_PROGRESS", "RESOLUTION_PROPOSED")),
            Map.entry("RESOLUTION_PROPOSED", List.of("RESOLVED", "IN_PROGRESS")),
            Map.entry("REOPENED", List.of("IN_PROGRESS", "FIELD_INSPECTION")),
            Map.entry("RESOLVED", List.of("CLOSED")),
            Map.entry("CLOSED", List.of()),
            Map.entry("REJECTED", List.of())
    );

    private final GrievanceRepository grievanceRepository;
    private final GrievanceService grievanceService;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;
    private final SlaService slaService;

    public OfficerService(
            GrievanceRepository grievanceRepository,
            GrievanceService grievanceService,
            AuditLogRepository auditLogRepository,
            NotificationService notificationService,
            SlaService slaService
    ) {
        this.grievanceRepository = grievanceRepository;
        this.grievanceService = grievanceService;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
        this.slaService = slaService;
    }

    public List<Map<String, Object>> getOfficerQueue(UserPrincipal principal) {
        List<GrievanceDocument> queue = ("DEPARTMENT_OFFICER".equalsIgnoreCase(principal.activeRole())
                && principal.departmentId() != null && !principal.departmentId().isBlank())
                ? grievanceRepository.findByDepartmentIdOrderByCreatedAtDesc(principal.departmentId())
                : grievanceRepository.findAllByOrderByCreatedAtDesc();

        return queue.stream().map(g -> {
            SlaService.SlaEvaluation sla = slaService.evaluateSlaStatus(g.getCreatedAt(), g.getSlaDeadline());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", g.getId());
            row.put("reference_number", g.getReferenceNumber());
            row.put("referenceNumber", g.getReferenceNumber());
            row.put("citizen_id", g.getCitizenId());
            row.put("user_phone", g.getUserPhone());
            row.put("department_id", g.getDepartmentId());
            row.put("category", g.getCategory());
            row.put("title", g.getTitle());
            row.put("description", g.getDescription());
            row.put("location_address", g.getLocationAddress());
            row.put("status", g.getStatus());
            row.put("priority", g.getPriority());
            row.put("sla_deadline", g.getSlaDeadline());
            row.put("created_at", g.getCreatedAt());
            row.put("slaStatus", sla.status());
            row.put("elapsedPercent", sla.elapsedPercent());
            row.put("overdueHours", sla.overdueHours());
            row.put("hoursRemaining", sla.hoursRemaining());
            return row;
        }).toList();
    }

    public GrievanceDocument updateStatus(
            UserPrincipal principal,
            String id,
            OfficerDtos.UpdateStatusRequest req,
            String ipAddress
    ) {
        GrievanceDocument grievance = grievanceService.findByIdOrReference(id);
        enforceDepartmentScope(principal, grievance);

        String currentStatus = grievance.getStatus() != null
                ? grievance.getStatus().toUpperCase()
                : "SUBMITTED";
        String targetStatus = req.status().trim().toUpperCase();

        List<String> validTargets = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, List.of());
        if (!validTargets.contains(targetStatus) && !"ADMINISTRATOR".equalsIgnoreCase(principal.activeRole())) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Illegal state transition from " + currentStatus + " to " + targetStatus,
                    Map.of("currentStatus", currentStatus, "allowedNextStates", validTargets)
            );
        }

        Instant now = Instant.now();
        grievance.setStatus(targetStatus);
        grievance.setUpdatedAt(now);
        if ("RESOLVED".equals(targetStatus)) {
            grievance.setResolvedAt(now);
        }
        if (req.resolutionProof() != null && !req.resolutionProof().isEmpty()) {
            grievance.setResolutionProof(new ArrayList<>(req.resolutionProof()));
        }

        String remarks = req.remarks() != null ? req.remarks().trim() : "";
        List<GrievanceDocument.TimelineEvent> timeline = grievance.getTimeline() != null
                ? new ArrayList<>(grievance.getTimeline())
                : new ArrayList<>();
        timeline.add(new GrievanceDocument.TimelineEvent(
                targetStatus.replace("_", " "),
                "Just now",
                !remarks.isEmpty() ? remarks : "Status updated to " + targetStatus + " by " + principal.phone(),
                true
        ));
        grievance.setTimeline(timeline);

        GrievanceDocument saved = grievanceRepository.save(grievance);

        auditLogRepository.save(new AuditLogDocument(
                principal.userId(),
                principal.activeRole(),
                "OFFICER_STATUS_UPDATE",
                "grievances",
                saved.getId(),
                ipAddress
        ));

        notificationService.createNotification(
                saved.getCitizenId(),
                saved.getUserPhone(),
                saved.getId(),
                "GRIEVANCE_STATUS_UPDATE",
                "Grievance " + targetStatus.replace("_", " "),
                !remarks.isEmpty()
                        ? remarks
                        : "Your grievance " + saved.getReferenceNumber() + " has been updated to " + targetStatus.replace("_", " ") + "."
        );

        return saved;
    }

    public GrievanceDocument.RemarkRecord addRemark(
            UserPrincipal principal,
            String id,
            OfficerDtos.AddRemarkRequest req
    ) {
        GrievanceDocument grievance = grievanceService.findByIdOrReference(id);
        enforceDepartmentScope(principal, grievance);

        boolean isInternal = req.isInternal() == null || req.isInternal();
        GrievanceDocument.RemarkRecord record = new GrievanceDocument.RemarkRecord(
                "rem-" + UUID.randomUUID().toString().substring(0, 8),
                grievance.getId(),
                principal.userId(),
                principal.activeRole(),
                req.remark().trim(),
                isInternal,
                Instant.now()
        );

        List<GrievanceDocument.RemarkRecord> remarks = grievance.getRemarks() != null
                ? new ArrayList<>(grievance.getRemarks())
                : new ArrayList<>();
        remarks.add(record);
        grievance.setRemarks(remarks);
        grievance.setUpdatedAt(Instant.now());

        grievanceRepository.save(grievance);
        return record;
    }

    private void enforceDepartmentScope(UserPrincipal principal, GrievanceDocument grievance) {
        if ("DEPARTMENT_OFFICER".equalsIgnoreCase(principal.activeRole())
                && principal.departmentId() != null
                && !principal.departmentId().isBlank()
                && !principal.departmentId().equals(grievance.getDepartmentId())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Access denied: grievance belongs to a different department"
            );
        }
    }
}
