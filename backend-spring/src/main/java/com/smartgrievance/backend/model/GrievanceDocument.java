package com.smartgrievance.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "grievances")
public class GrievanceDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("reference_number")
    @JsonProperty("reference_number")
    private String referenceNumber;

    @Indexed
    @Field("citizen_id")
    @JsonProperty("citizen_id")
    private String citizenId;

    @Indexed
    @Field("user_phone")
    @JsonProperty("user_phone")
    private String userPhone;

    @Indexed
    @Field("department_id")
    @JsonProperty("department_id")
    private String departmentId;

    @Field("category_id")
    @JsonProperty("category_id")
    private String categoryId;

    private String category;
    private String title;
    private String description;

    @Field("location_address")
    @JsonProperty("location_address")
    private String locationAddress;

    private Double latitude;
    private Double longitude;

    @Field("district_id")
    @JsonProperty("district_id")
    private String districtId;

    @Field("jurisdiction_id")
    @JsonProperty("jurisdiction_id")
    private String jurisdictionId;

    @Indexed
    private String status;

    private String priority;

    @Field("sla_deadline")
    @JsonProperty("sla_deadline")
    private Instant slaDeadline;

    @Field("is_escalated")
    @JsonProperty("is_escalated")
    private boolean escalated;

    @Field("escalation_level")
    @JsonProperty("escalation_level")
    private int escalationLevel;

    @Field("assigned_officer_id")
    @JsonProperty("assigned_officer_id")
    private String assignedOfficerId;

    private List<String> attachments = new ArrayList<>();
    private List<String> resolutionProof = new ArrayList<>();
    private List<TimelineEvent> timeline = new ArrayList<>();
    private List<RemarkRecord> remarks = new ArrayList<>();
    private FeedbackRecord feedback;

    @Field("resolved_at")
    @JsonProperty("resolved_at")
    private Instant resolvedAt;

    @Field("created_at")
    @JsonProperty("created_at")
    private Instant createdAt;

    @Field("updated_at")
    @JsonProperty("updated_at")
    private Instant updatedAt;

    @JsonProperty("referenceNumber")
    public String getReferenceNumberCamel() {
        return referenceNumber;
    }

    @JsonProperty("userPhone")
    public String getUserPhoneCamel() {
        return userPhone;
    }

    @JsonProperty("locationAddress")
    public String getLocationAddressCamel() {
        return locationAddress;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
    public String getCitizenId() { return citizenId; }
    public void setCitizenId(String citizenId) { this.citizenId = citizenId; }
    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocationAddress() { return locationAddress; }
    public void setLocationAddress(String locationAddress) { this.locationAddress = locationAddress; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getDistrictId() { return districtId; }
    public void setDistrictId(String districtId) { this.districtId = districtId; }
    public String getJurisdictionId() { return jurisdictionId; }
    public void setJurisdictionId(String jurisdictionId) { this.jurisdictionId = jurisdictionId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public Instant getSlaDeadline() { return slaDeadline; }
    public void setSlaDeadline(Instant slaDeadline) { this.slaDeadline = slaDeadline; }
    public boolean isEscalated() { return escalated; }
    public void setEscalated(boolean escalated) { this.escalated = escalated; }
    public int getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(int escalationLevel) { this.escalationLevel = escalationLevel; }
    public String getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(String assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }
    public List<String> getAttachments() { return attachments; }
    public void setAttachments(List<String> attachments) { this.attachments = attachments; }
    public List<String> getResolutionProof() { return resolutionProof; }
    public void setResolutionProof(List<String> resolutionProof) { this.resolutionProof = resolutionProof; }
    public List<TimelineEvent> getTimeline() { return timeline; }
    public void setTimeline(List<TimelineEvent> timeline) { this.timeline = timeline; }
    public List<RemarkRecord> getRemarks() { return remarks; }
    public void setRemarks(List<RemarkRecord> remarks) { this.remarks = remarks; }
    public FeedbackRecord getFeedback() { return feedback; }
    public void setFeedback(FeedbackRecord feedback) { this.feedback = feedback; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public record TimelineEvent(String title, String timestamp, String description, boolean isCompleted) {}

    public record RemarkRecord(
            String id,
            @JsonProperty("grievance_id") String grievanceId,
            @JsonProperty("author_id") String authorId,
            @JsonProperty("author_role") String authorRole,
            String remark,
            boolean isInternal,
            @JsonProperty("created_at") Instant createdAt
    ) {}

    public record FeedbackRecord(
            String id,
            @JsonProperty("grievance_id") String grievanceId,
            int rating,
            String comments,
            @JsonProperty("created_at") Instant createdAt
    ) {}
}
