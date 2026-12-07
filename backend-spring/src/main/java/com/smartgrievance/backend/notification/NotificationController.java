package com.smartgrievance.backend.notification;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.model.NotificationDocument;
import com.smartgrievance.backend.repository.NotificationRepository;
import com.smartgrievance.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping({"/api/v1/notifications", "/api/notifications"})
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationDocument>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest req
    ) {
        List<NotificationDocument> list = notificationRepository
                .findByUserIdOrUserPhoneOrderByCreatedAtDesc(principal.userId(), principal.phone());
        return ResponseEntity.ok(ApiResponse.success(list, "Notifications retrieved", req.getRequestURI()));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationDocument>> markAsRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            HttpServletRequest req
    ) {
        NotificationDocument notif = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));

        boolean ownsById = Objects.equals(principal.userId(), notif.getUserId());
        boolean ownsByPhone = Objects.equals(principal.phone(), notif.getUserPhone());
        if (!ownsById && !ownsByPhone && !"ADMINISTRATOR".equalsIgnoreCase(principal.activeRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to modify this notification");
        }

        notif.setRead(true);
        notif.setReadAt(Instant.now());
        NotificationDocument saved = notificationRepository.save(notif);
        return ResponseEntity.ok(ApiResponse.success(saved, "Notification marked as read", req.getRequestURI()));
    }
}
