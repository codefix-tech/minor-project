package com.smartgrievance.backend.health;

import com.smartgrievance.backend.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.bson.Document;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final ObjectProvider<MongoTemplate> mongoTemplateProvider;

    public HealthController(ObjectProvider<MongoTemplate> mongoTemplateProvider) {
        this.mongoTemplateProvider = mongoTemplateProvider;
    }

    @GetMapping({"/api/v1/health", "/api/health"})
    public ResponseEntity<ApiResponse<Map<String, Object>>> health(HttpServletRequest request) {
        String dbStatus = checkMongoStatus();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "healthy");
        payload.put("service", "smart-grievance-backend");
        payload.put("version", "1.0.0");
        payload.put("storage", "mongodb");
        payload.put("databaseStatus", dbStatus);
        payload.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(
                ApiResponse.success(payload, "Smart Grievance API v1 is operational", request.getRequestURI())
        );
    }

    private String checkMongoStatus() {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return "not_configured";
        }
        try {
            mongoTemplate.executeCommand(new Document("ping", 1));
            return "connected";
        } catch (Exception ex) {
            return "unreachable";
        }
    }
}
