package ru.mirea.dentalclinic.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Типизированные настройки раздела app.* из application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String clinicZone,
        boolean permanentDeleteEnabled,
        boolean cookieSecure,
        int maxPageSize,
        Jwt jwt,
        Security security,
        Bootstrap bootstrap,
        Cors cors) {

    public record Jwt(String secretBase64, String issuer, long accessMinutes, long refreshDays) {
    }

    public record Security(int maxFailedAttempts, long lockMinutes) {
    }

    public record Bootstrap(String email, String name, String password) {
    }

    public record Cors(List<String> allowedOrigins) {
    }
}
