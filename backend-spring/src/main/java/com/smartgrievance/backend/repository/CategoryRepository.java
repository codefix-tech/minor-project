package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.CategoryDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends MongoRepository<CategoryDocument, String> {
    List<CategoryDocument> findByDepartmentId(String departmentId);
    Optional<CategoryDocument> findByCategoryKey(String categoryKey);
}
