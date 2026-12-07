package com.smartgrievance.backend.security;

import java.util.List;

public record UserPrincipal(
        String userId,
        String phone,
        String activeRole,
        List<String> roles,
        String departmentId,
        String jurisdictionId,
        String district
) {
}
