package com.smartgrievance.backend.repository;

import com.smartgrievance.backend.model.NotificationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<NotificationDocument, String> {
    List<NotificationDocument> findByUserIdOrUserPhoneOrderByCreatedAtDesc(String userId, String userPhone);
}
