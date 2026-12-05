package ru.mirea.dentalclinic.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds,
                           String refreshToken, boolean mustChangePassword, UserResponse user) {
}
