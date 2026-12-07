package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.WardDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface WardRepository extends MongoRepository<WardDocument, String> {
    List<WardDocument> findByDistrictId(String districtId);
}
