package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.DepartmentDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DepartmentRepository extends MongoRepository<DepartmentDocument, String> {
}
