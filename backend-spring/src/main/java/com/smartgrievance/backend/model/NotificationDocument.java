package com.smartgrievance.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Document(collection = "notifications")
public class NotificationDocument {

    @Id
    private String id;

    @Indexed
    @Field("user_id")
    @JsonProperty("user_id")
    private String userId;

    @Indexed
    @Field("user_phone")
    @JsonProperty("user_phone")
    private String userPhone;

    @Field("grievance_id")
    @JsonProperty("grievance_id")
    private String grievanceId;

    private String type;
    private String title;
    private String message;

    @Field("is_read")
    @JsonProperty("is_read")
    private boolean read;

    @Field("read_at")
    @JsonProperty("read_at")
    private Instant readAt;

    @Field("created_at")
    @JsonProperty("created_at")
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public String getGrievanceId() { return grievanceId; }
    public void setGrievanceId(String grievanceId) { this.grievanceId = grievanceId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
