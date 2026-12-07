package com.smartgrievance.backend.notification;

import com.smartgrievance.backend.model.NotificationDocument;
import com.smartgrievance.backend.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public NotificationDocument createNotification(
            String userId,
            String userPhone,
            String grievanceId,
            String type,
            String title,
            String message
    ) {
        NotificationDocument doc = new NotificationDocument();
        doc.setId("notif-" + UUID.randomUUID().toString().substring(0, 8));
        doc.setUserId(userId);
        doc.setUserPhone(userPhone);
        doc.setGrievanceId(grievanceId);
        doc.setType(type);
        doc.setTitle(title);
        doc.setMessage(message);
        doc.setRead(false);
        doc.setCreatedAt(Instant.now());
        return notificationRepository.save(doc);
    }
}
