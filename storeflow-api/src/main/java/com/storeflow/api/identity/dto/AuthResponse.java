package com.storeflow.api.identity.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Long expiresIn,
        Long userId,
        String fullName
) {
}
