package com.smartgrievance.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "districts")
public class DistrictDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String code;

    private String name;
    private String hq;

    public DistrictDocument() {}

    public DistrictDocument(String id, String code, String name, String hq) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.hq = hq;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHq() { return hq; }
    public void setHq(String hq) { this.hq = hq; }
}
