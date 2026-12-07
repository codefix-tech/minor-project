package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.DistrictDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DistrictRepository extends MongoRepository<DistrictDocument, String> {
}
