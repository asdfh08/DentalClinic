package ru.mirea.dentalclinic.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.domain.AuditType;
import ru.mirea.dentalclinic.domain.Dentist;
import ru.mirea.dentalclinic.domain.Specialization;
import ru.mirea.dentalclinic.dto.DentistRequest;
import ru.mirea.dentalclinic.dto.DentistResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.error.ConflictException;
import ru.mirea.dentalclinic.error.NotFoundException;
import ru.mirea.dentalclinic.filter.LikeUtils;
import ru.mirea.dentalclinic.repository.AppointmentRepository;
import ru.mirea.dentalclinic.repository.DentistRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Справочник врачей: просмотр доступен всем, изменение — только администратору. */
@Service
public class DentistService {

    private static final String ENTITY = "Dentist";

    private final DentistRepository dentists;
    private final AppointmentRepository appointments;
    private final AppointmentRules rules;
    private final AuditService audit;
    private final Clock clock;

    public DentistService(DentistRepository dentists, AppointmentRepository appointments,
                          AppointmentRules rules, AuditService audit, Clock clock) {
        this.dentists = dentists;
        this.appointments = appointments;
        this.rules = rules;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<DentistResponse> search(String q, Specialization specialization, Boolean active,
                                                Pageable pageable) {
        Specification<Dentist> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            for (String term : LikeUtils.terms(q)) {
                String pattern = LikeUtils.contains(term);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("fullName")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("code")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("branch")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("phone")), pattern, '\\')));
            }
            if (specialization != null) {
                predicates.add(cb.equal(root.get("specialization"), specialization));
            }
            if (active != null) {
                predicates.add(cb.equal(root.<Boolean>get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.of(dentists.findAll(spec, pageable).map(DentistResponse::from));
    }

    @Transactional(readOnly = true)
    public DentistResponse get(UUID id) {
        return DentistResponse.from(load(id));
    }

    @Transactional
    public DentistResponse create(DentistRequest r) {
        String phone = rules.normalizePhone(r.phone());
        if (dentists.existsByPhone(phone)) {
            throw new ConflictException("Врач с телефоном " + phone + " уже существует");
        }
        Dentist d = new Dentist();
        d.setCode(r.code() == null || r.code().isBlank() ? generateCode() : r.code().trim().toUpperCase());
        if (dentists.existsByCode(d.getCode())) {
            throw new ConflictException("Врач с кодом " + d.getCode() + " уже существует");
        }
        fill(d, r, phone);
        Dentist saved = dentists.saveAndFlush(d);
        audit.record(AuditType.DENTIST_CREATED, ENTITY, saved.getId(), "Добавлен врач " + saved.getFullName());
        return DentistResponse.from(saved);
    }

    @Transactional
    public DentistResponse update(UUID id, DentistRequest r) {
        Dentist d = load(id);
        if (r.version() == null || !Objects.equals(r.version(), d.getVersion())) {
            throw new ConflictException("VERSION_CONFLICT",
                    "Данные врача были изменены (или не передан version). Обновите данные");
        }
        String phone = rules.normalizePhone(r.phone());
        if (!phone.equals(d.getPhone()) && dentists.existsByPhone(phone)) {
            throw new ConflictException("Врач с телефоном " + phone + " уже существует");
        }
        if (r.code() != null && !r.code().isBlank() && !r.code().trim().equalsIgnoreCase(d.getCode())) {
            String code = r.code().trim().toUpperCase();
            if (dentists.existsByCode(code)) {
                throw new ConflictException("Врач с кодом " + code + " уже существует");
            }
            d.setCode(code);
        }
        fill(d, r, phone);
        d.touch();
        Dentist saved = dentists.saveAndFlush(d);
        audit.record(AuditType.DENTIST_UPDATED, ENTITY, saved.getId(), "Изменён врач " + saved.getFullName());
        return DentistResponse.from(saved);
    }

    /** Включение и отключение вместо физического удаления. */
    @Transactional
    public DentistResponse setActive(UUID id, boolean active) {
        Dentist d = load(id);
        if (d.isActive() == active) {
            throw new ConflictException(active ? "Врач уже включён" : "Врач уже отключён");
        }
        if (!active) {
            long future = appointments.countFutureActive(id, AppointmentRules.ACTIVE_STATUSES,
                    LocalDateTime.now(clock));
            if (future > 0) {
                throw new ConflictException("DENTIST_HAS_APPOINTMENTS", "Нельзя отключить врача: у него "
                        + future + " активных предстоящих записей");
            }
        }
        d.setActive(active);
        d.touch();
        Dentist saved = dentists.saveAndFlush(d);
        audit.record(active ? AuditType.DENTIST_ENABLED : AuditType.DENTIST_DISABLED, ENTITY, id,
                (active ? "Включён врач " : "Отключён врач ") + saved.getFullName());
        return DentistResponse.from(saved);
    }

    private void fill(Dentist d, DentistRequest r, String phone) {
        d.setFullName(r.fullName().trim());
        d.setPhone(phone);
        d.setSpecialization(r.specialization());
        d.setCabinet(r.cabinet());
        d.setBranch(r.branch().trim());
    }

    private String generateCode() {
        long n = dentists.count() + 1;
        String code = String.format("DOC-%03d", n);
        while (dentists.existsByCode(code)) {
            n++;
            code = String.format("DOC-%03d", n);
        }
        return code;
    }

    private Dentist load(UUID id) {
        return dentists.findById(id).orElseThrow(() -> new NotFoundException("Врач не найден"));
    }
}
