package com.smartgrievance.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "categories")
public class CategoryDocument {

    @Id
    private String id;

    @Indexed
    @Field("department_id")
    @JsonProperty("department_id")
    private String departmentId;

    @Indexed(unique = true)
    @Field("category_key")
    @JsonProperty("category_key")
    private String categoryKey;

    private String name;

    @Field("default_priority")
    @JsonProperty("default_priority")
    private String defaultPriority;

    @Field("default_sla_hours")
    @JsonProperty("default_sla_hours")
    private int defaultSlaHours;

    public CategoryDocument() {}

    public CategoryDocument(String id, String departmentId, String categoryKey, String name, String defaultPriority, int defaultSlaHours) {
        this.id = id;
        this.departmentId = departmentId;
        this.categoryKey = categoryKey;
        this.name = name;
        this.defaultPriority = defaultPriority;
        this.defaultSlaHours = defaultSlaHours;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }

    public String getCategoryKey() { return categoryKey; }
    public void setCategoryKey(String categoryKey) { this.categoryKey = categoryKey; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDefaultPriority() { return defaultPriority; }
    public void setDefaultPriority(String defaultPriority) { this.defaultPriority = defaultPriority; }

    public int getDefaultSlaHours() { return defaultSlaHours; }
    public void setDefaultSlaHours(int defaultSlaHours) { this.defaultSlaHours = defaultSlaHours; }
}
