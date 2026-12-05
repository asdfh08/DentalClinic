package ru.mirea.dentalclinic.service;

import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.domain.AuditEvent;
import ru.mirea.dentalclinic.domain.AuditType;
import ru.mirea.dentalclinic.dto.AuditEventResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.filter.AuditFilter;
import ru.mirea.dentalclinic.filter.AuditSpecifications;
import ru.mirea.dentalclinic.repository.AuditEventRepository;
import ru.mirea.dentalclinic.security.AuthenticatedUser;
import ru.mirea.dentalclinic.security.CurrentUser;

import java.util.UUID;

/** Журнал аудита. Запись идёт в отдельной транзакции, чтобы неудачные входы не откатывались. */
@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    /** Событие от имени текущего пользователя (или anonymous). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditType type, String entityType, UUID entityId, String description) {
        AuthenticatedUser user = CurrentUser.get().orElse(null);
        save(user == null ? null : user.id(), user == null ? "anonymous" : user.email(),
                type, entityType, entityId, description);
    }

    /** Событие от имени явно указанного пользователя (вход, выход, смена пароля). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAs(UUID userId, String username, AuditType type, String entityType, UUID entityId,
                         String description) {
        save(userId, username, type, entityType, entityId, description);
    }

    private void save(UUID userId, String username, AuditType type, String entityType, UUID entityId,
                      String description) {
        repository.save(new AuditEvent(userId, username, type, entityType, entityId, description,
                MDC.get("correlationId")));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEventResponse> search(AuditFilter filter, Pageable pageable) {
        Page<AuditEvent> page = repository.findAll(AuditSpecifications.from(filter), pageable);
        return PageResponse.of(page.map(AuditEventResponse::from));
    }
}
