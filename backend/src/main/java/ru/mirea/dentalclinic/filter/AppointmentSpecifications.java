package ru.mirea.dentalclinic.filter;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.dentalclinic.domain.Appointment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Безопасная фильтрация: запрос собирается через JPA Criteria API,
 * все значения передаются параметрами, строка пользователя в SQL/JPQL не подставляется.
 */
public final class AppointmentSpecifications {

    private AppointmentSpecifications() {
    }

    public static Specification<Appointment> from(AppointmentFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            for (String term : LikeUtils.terms(f.q())) {
                String pattern = LikeUtils.contains(term);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("patientFullName")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("patientPhone")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("patientEmail")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("code")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("complaint")), pattern, '\\'),
                        cb.like(cb.lower(root.get("dentist").<String>get("fullName")), pattern, '\\')));
            }

            if (f.dentistId() != null) {
                predicates.add(cb.equal(root.get("dentist").<UUID>get("id"), f.dentistId()));
            }
            if (f.status() != null) {
                predicates.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.firstVisit() != null) {
                predicates.add(cb.equal(root.<Boolean>get("firstVisit"), f.firstVisit()));
            }
            if (f.urgency() != null) {
                predicates.add(cb.equal(root.get("urgencyLevel"), f.urgency()));
            }

            if (f.tag() != null && !f.tag().isBlank()) {
                Subquery<UUID> sub = query.subquery(UUID.class);
                Root<Appointment> subRoot = sub.from(Appointment.class);
                Join<Appointment, String> tagJoin = subRoot.join("tags");
                sub.select(subRoot.<UUID>get("id")).where(
                        cb.equal(subRoot.<UUID>get("id"), root.<UUID>get("id")),
                        cb.equal(tagJoin, f.tag().trim().toLowerCase(Locale.ROOT)));
                predicates.add(cb.exists(sub));
            }

            switch (f.archiveOrDefault()) {
                case ACTIVE -> predicates.add(cb.isFalse(root.<Boolean>get("archived")));
                case ARCHIVED -> predicates.add(cb.isTrue(root.<Boolean>get("archived")));
                case ALL -> { }
            }

            if (f.priceValue() != null) {
                var price = root.<BigDecimal>get("price");
                BigDecimal value = f.priceValue();
                predicates.add(switch (f.priceOpOrDefault()) {
                    case EQ -> cb.equal(price, value);
                    case NE -> cb.notEqual(price, value);
                    case GT -> cb.greaterThan(price, value);
                    case GTE -> cb.greaterThanOrEqualTo(price, value);
                    case LT -> cb.lessThan(price, value);
                    case LTE -> cb.lessThanOrEqualTo(price, value);
                });
            }

            if (f.dateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<java.time.LocalDateTime>get("appointmentTime"), f.dateFrom().atStartOfDay()));
            }
            if (f.dateTo() != null) {
                predicates.add(cb.lessThan(root.<java.time.LocalDateTime>get("appointmentTime"), f.dateTo().plusDays(1).atStartOfDay()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
