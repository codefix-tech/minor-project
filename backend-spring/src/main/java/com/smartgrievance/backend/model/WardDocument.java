package com.smartgrievance.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "wards")
public class WardDocument {

    @Id
    private String id;

    @Indexed
    @Field("district_id")
    @JsonProperty("district_id")
    private String districtId;

    private String name;

    public WardDocument() {}

    public WardDocument(String id, String districtId, String name) {
        this.id = id;
        this.districtId = districtId;
        this.name = name;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDistrictId() { return districtId; }
    public void setDistrictId(String districtId) { this.districtId = districtId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
