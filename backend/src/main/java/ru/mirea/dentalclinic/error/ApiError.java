package ru.mirea.dentalclinic.error;

import java.time.Instant;
import java.util.List;

/** Единый JSON-формат ошибки. Стек-трейс клиенту никогда не возвращается. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        String correlationId,
        List<FieldViolation> details) {

    public record FieldViolation(String field, String message) {
    }
}
