package ru.mirea.dentalclinic.filter;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.dentalclinic.domain.AuditEvent;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public final class AuditSpecifications {

    private AuditSpecifications() {
    }

    public static Specification<AuditEvent> from(AuditFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            for (String term : LikeUtils.terms(f.q())) {
                String pattern = LikeUtils.contains(term);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("description")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("username")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("correlationId")), pattern, '\\')));
            }
            if (f.eventType() != null) {
                predicates.add(cb.equal(root.get("eventType"), f.eventType()));
            }
            if (f.entityType() != null && !f.entityType().isBlank()) {
                predicates.add(cb.equal(root.<String>get("entityType"), f.entityType().trim()));
            }
            if (f.username() != null && !f.username().isBlank()) {
                predicates.add(cb.like(cb.lower(root.<String>get("username")),
                        LikeUtils.contains(f.username().trim().toLowerCase()), '\\'));
            }
            if (f.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<java.time.Instant>get("createdAt"),
                        f.from().atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            if (f.to() != null) {
                predicates.add(cb.lessThan(root.<java.time.Instant>get("createdAt"),
                        f.to().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
