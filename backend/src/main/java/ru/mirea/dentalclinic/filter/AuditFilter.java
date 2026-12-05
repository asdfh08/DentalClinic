package ru.mirea.dentalclinic.filter;

import org.springframework.format.annotation.DateTimeFormat;
import ru.mirea.dentalclinic.domain.AuditType;

import java.time.LocalDate;

/** Поиск по журналу аудита. */
public record AuditFilter(
        String q,
        AuditType eventType,
        String entityType,
        String username,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
}
