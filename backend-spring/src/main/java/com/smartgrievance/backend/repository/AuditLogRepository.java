package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.AuditLogDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLogDocument, String> {
}
