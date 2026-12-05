package ru.mirea.dentalclinic.dto;

import ru.mirea.dentalclinic.domain.AuditEvent;
import ru.mirea.dentalclinic.domain.AuditType;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(UUID id, UUID userId, String username, AuditType eventType, String entityType,
                                 UUID entityId, String description, String correlationId, Instant createdAt) {

    public static AuditEventResponse from(AuditEvent e) {
        return new AuditEventResponse(e.getId(), e.getUserId(), e.getUsername(), e.getEventType(), e.getEntityType(),
                e.getEntityId(), e.getDescription(), e.getCorrelationId(), e.getCreatedAt());
    }
}
