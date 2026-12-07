package com.smartgrievance.backend.user;

public final class UserDtos {

    private UserDtos() {}

    public record UpdateProfileRequest(
            String fullName,
            String email,
            String district,
            String photoUrl
    ) {}
}
