package com.smartgrievance.backend.grievance;

import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.model.AuditLogDocument;
import com.smartgrievance.backend.model.CategoryDocument;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.notification.NotificationService;
import com.smartgrievance.backend.repository.AuditLogRepository;
import com.smartgrievance.backend.repository.CategoryRepository;
import com.smartgrievance.backend.repository.GrievanceRepository;
import com.smartgrievance.backend.security.UserPrincipal;
import com.smartgrievance.backend.sla.SlaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class GrievanceService {

    private final GrievanceRepository grievanceRepository;
    private final CategoryRepository categoryRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;
    private final SlaService slaService;

    public GrievanceService(
            GrievanceRepository grievanceRepository,
            CategoryRepository categoryRepository,
            AuditLogRepository auditLogRepository,
            NotificationService notificationService,
            SlaService slaService
    ) {
        this.grievanceRepository = grievanceRepository;
        this.categoryRepository = categoryRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
        this.slaService = slaService;
    }

    public List<GrievanceDocument> listGrievances(
            UserPrincipal principal,
            String status,
            String category,
            String priority
    ) {
        List<GrievanceDocument> list = "CITIZEN".equalsIgnoreCase(principal.activeRole())
                ? grievanceRepository.findByCitizenIdOrUserPhoneOrderByCreatedAtDesc(
                        principal.userId(), principal.phone())
                : grievanceRepository.findAllByOrderByCreatedAtDesc();

        return list.stream()
                .filter(g -> status == null || status.isBlank()
                        || status.equalsIgnoreCase(g.getStatus()))
                .filter(g -> category == null || category.isBlank()
                        || category.equalsIgnoreCase(g.getCategory()))
                .filter(g -> priority == null || priority.isBlank()
                        || priority.equalsIgnoreCase(g.getPriority()))
                .toList();
    }

    public GrievanceDocument getGrievanceById(UserPrincipal principal, String id) {
        GrievanceDocument grievance = findByIdOrReference(id);
        enforceCitizenOwnershipIfCitizen(principal, grievance);
        return grievance;
    }

    public GrievanceDocument submitGrievance(
            UserPrincipal principal,
            GrievanceDtos.SubmitGrievanceRequest req,
            String ipAddress
    ) {
        CategoryDocument matchedCategory = resolveCategory(req.categoryId(), req.category());
        String departmentId = matchedCategory != null ? matchedCategory.getDepartmentId() : "dept-other";
        String categoryName = matchedCategory != null
                ? matchedCategory.getName()
                : (req.category() != null && !req.category().isBlank() ? req.category().trim() : "Other Services");

        long count = grievanceRepository.count();
        String refNumber = String.format("GRV-2026-%04d", count + 101);
        String grievanceId = "grv-" + UUID.randomUUID().toString().substring(0, 8);
        String priority = (req.priority() != null && !req.priority().isBlank())
                ? req.priority().trim().toUpperCase()
                : "MEDIUM";
        Instant now = Instant.now();

        GrievanceDocument doc = new GrievanceDocument();
        doc.setId(grievanceId);
        doc.setReferenceNumber(refNumber);
        doc.setCitizenId(principal.userId());
        doc.setUserPhone(principal.phone());
        doc.setDepartmentId(departmentId);
        doc.setCategoryId(matchedCategory != null ? matchedCategory.getId() : null);
        doc.setCategory(categoryName);
        doc.setTitle(req.title().trim());
        doc.setDescription(req.description().trim());
        doc.setLocationAddress(req.locationAddress().trim());
        doc.setLatitude(req.latitude());
        doc.setLongitude(req.longitude());
        doc.setDistrictId("dist-02");
        doc.setJurisdictionId("jur-dehradun-01");
        doc.setStatus("SUBMITTED");
        doc.setPriority(priority);
        doc.setSlaDeadline(slaService.calculateDeadline(priority));
        doc.setAttachments(req.attachments() != null ? new ArrayList<>(req.attachments()) : new ArrayList<>());
        doc.setTimeline(new ArrayList<>(List.of(
                new GrievanceDocument.TimelineEvent(
                        "Grievance Submitted",
                        "Just now",
                        "Successfully registered with reference number " + refNumber,
                        true
                )
        )));
        doc.setCreatedAt(now);
        doc.setUpdatedAt(now);

        GrievanceDocument saved = grievanceRepository.save(doc);

        auditLogRepository.save(new AuditLogDocument(
                principal.userId(),
                principal.activeRole(),
                "GRIEVANCE_SUBMITTED",
                "grievances",
                saved.getId(),
                ipAddress
        ));

        notificationService.createNotification(
                principal.userId(),
                principal.phone(),
                saved.getId(),
                "GRIEVANCE_SUBMITTED",
                "Grievance Registered",
                "Your grievance " + refNumber + " has been received and routed to " + categoryName + "."
        );

        return saved;
    }

    public GrievanceDocument.FeedbackRecord submitFeedback(
            UserPrincipal principal,
            String id,
            GrievanceDtos.FeedbackRequest req
    ) {
        GrievanceDocument grievance = findByIdOrReference(id);
        enforceCitizenOwnershipIfCitizen(principal, grievance);

        GrievanceDocument.FeedbackRecord feedback = new GrievanceDocument.FeedbackRecord(
                "fb-" + UUID.randomUUID().toString().substring(0, 8),
                grievance.getId(),
                req.rating(),
                req.comments() != null ? req.comments().trim() : "",
                Instant.now()
        );

        grievance.setFeedback(feedback);
        grievance.setStatus("CLOSED");
        List<GrievanceDocument.TimelineEvent> timeline = grievance.getTimeline() != null
                ? new ArrayList<>(grievance.getTimeline())
                : new ArrayList<>();
        timeline.add(new GrievanceDocument.TimelineEvent(
                "Citizen Feedback & Closure",
                "Just now",
                "Citizen rated resolution " + req.rating() + "/5 stars. Grievance closed.",
                true
        ));
        grievance.setTimeline(timeline);
        grievance.setUpdatedAt(Instant.now());

        grievanceRepository.save(grievance);
        return feedback;
    }

    public GrievanceDocument requestReopen(
            UserPrincipal principal,
            String id,
            GrievanceDtos.ReopenRequest req
    ) {
        GrievanceDocument grievance = findByIdOrReference(id);
        enforceCitizenOwnershipIfCitizen(principal, grievance);

        grievance.setStatus("REOPENED");
        List<GrievanceDocument.TimelineEvent> timeline = grievance.getTimeline() != null
                ? new ArrayList<>(grievance.getTimeline())
                : new ArrayList<>();
        timeline.add(new GrievanceDocument.TimelineEvent(
                "Reopened by Citizen",
                "Just now",
                "Citizen requested reopening: \"" + req.reason().trim() + "\"",
                true
        ));
        grievance.setTimeline(timeline);
        if (req.attachments() != null && !req.attachments().isEmpty()) {
            List<String> attachments = grievance.getAttachments() != null
                    ? new ArrayList<>(grievance.getAttachments())
                    : new ArrayList<>();
            attachments.addAll(req.attachments());
            grievance.setAttachments(attachments);
        }
        grievance.setUpdatedAt(Instant.now());

        GrievanceDocument saved = grievanceRepository.save(grievance);

        notificationService.createNotification(
                saved.getCitizenId(),
                saved.getUserPhone(),
                saved.getId(),
                "GRIEVANCE_REOPENED",
                "Grievance Reopened",
                "Grievance " + saved.getReferenceNumber() + " has been reopened for supervisory review."
        );

        return saved;
    }

    public GrievanceDocument findByIdOrReference(String id) {
        return grievanceRepository.findById(id)
                .or(() -> grievanceRepository.findByReferenceNumber(id))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Grievance not found"));
    }

    private void enforceCitizenOwnershipIfCitizen(UserPrincipal principal, GrievanceDocument grievance) {
        if ("CITIZEN".equalsIgnoreCase(principal.activeRole())) {
            boolean ownsById = Objects.equals(principal.userId(), grievance.getCitizenId());
            boolean ownsByPhone = Objects.equals(principal.phone(), grievance.getUserPhone());
            if (!ownsById && !ownsByPhone) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to access this grievance");
            }
        }
    }

    private CategoryDocument resolveCategory(String categoryId, String categoryName) {
        List<CategoryDocument> categories = categoryRepository.findAll();
        return categories.stream()
                .filter(c -> (categoryId != null && (categoryId.equals(c.getId()) || categoryId.equals(c.getCategoryKey())))
                        || (categoryName != null && categoryName.equalsIgnoreCase(c.getName())))
                .findFirst()
                .orElse(null);
    }
}
