package com.smartgrievance.backend.user;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.model.UserDocument;
import com.smartgrievance.backend.repository.UserRepository;
import com.smartgrievance.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/users", "/api/profile"})
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest req
    ) {
        UserDocument user = findUserOrThrow(principal);

        Map<String, Object> profile = toProfileMap(user);
        profile.put("primaryRole", user.getPrimaryRole());
        profile.put("roles", user.getRoles() != null ? user.getRoles() : List.of(user.getPrimaryRole()));

        return ResponseEntity.ok(ApiResponse.success(profile, "Profile retrieved", req.getRequestURI()));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody UserDtos.UpdateProfileRequest request,
            HttpServletRequest req
    ) {
        UserDocument user = findUserOrThrow(principal);

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.email() != null) {
            user.setEmail(request.email().trim());
        }
        if (request.district() != null && !request.district().isBlank()) {
            user.setDistrict(request.district().trim());
        }
        if (request.photoUrl() != null) {
            user.setPhotoUrl(request.photoUrl());
        }
        user.setUpdatedAt(Instant.now());

        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(
                toProfileMap(user), "Profile updated successfully", req.getRequestURI()
        ));
    }

    private UserDocument findUserOrThrow(UserPrincipal principal) {
        return userRepository.findById(principal.userId())
                .or(() -> userRepository.findByPhoneNumber(principal.phone()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Map<String, Object> toProfileMap(UserDocument user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("phoneNumber", user.getPhoneNumber());
        map.put("fullName", user.getFullName());
        map.put("email", user.getEmail());
        map.put("district", user.getDistrict());
        map.put("photoUrl", user.getPhotoUrl());
        return map;
    }
}
