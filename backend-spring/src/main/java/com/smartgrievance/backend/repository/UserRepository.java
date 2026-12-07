package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.UserDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserRepository extends MongoRepository<UserDocument, String> {
    Optional<UserDocument> findByPhoneNumber(String phoneNumber);
}
