package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.GrievanceDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface GrievanceRepository extends MongoRepository<GrievanceDocument, String> {
    Optional<GrievanceDocument> findByReferenceNumber(String referenceNumber);
    List<GrievanceDocument> findAllByOrderByCreatedAtDesc();
    List<GrievanceDocument> findByDepartmentIdOrderByCreatedAtDesc(String departmentId);
    List<GrievanceDocument> findByCitizenIdOrUserPhoneOrderByCreatedAtDesc(String citizenId, String userPhone);
}
