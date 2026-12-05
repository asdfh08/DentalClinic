package ru.mirea.dentalclinic.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.domain.AuditType;
import ru.mirea.dentalclinic.domain.Role;
import ru.mirea.dentalclinic.domain.UserAccount;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.dto.UserCreateRequest;
import ru.mirea.dentalclinic.dto.UserResponse;
import ru.mirea.dentalclinic.dto.UserUpdateRequest;
import ru.mirea.dentalclinic.dto.UserWithPasswordResponse;
import ru.mirea.dentalclinic.error.ConflictException;
import ru.mirea.dentalclinic.error.NotFoundException;
import ru.mirea.dentalclinic.filter.LikeUtils;
import ru.mirea.dentalclinic.repository.UserAccountRepository;
import ru.mirea.dentalclinic.security.CurrentUser;
import ru.mirea.dentalclinic.security.TemporaryPasswordGenerator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Администрирование пользователей. */
@Service
public class UserAdminService {

    private static final String ENTITY = "User";

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final TemporaryPasswordGenerator generator;
    private final AuthService authService;
    private final AuditService audit;

    public UserAdminService(UserAccountRepository users, PasswordEncoder encoder,
                            TemporaryPasswordGenerator generator, AuthService authService, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.generator = generator;
        this.authService = authService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String q, Boolean active, Pageable pageable) {
        Specification<UserAccount> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            for (String term : LikeUtils.terms(q)) {
                String pattern = LikeUtils.contains(term);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("email")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("fullName")), pattern, '\\')));
            }
            if (active != null) {
                predicates.add(cb.equal(root.<Boolean>get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.of(users.findAll(spec, pageable).map(UserResponse::from));
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.from(load(id));
    }

    @Transactional
    public UserWithPasswordResponse create(UserCreateRequest r) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ConflictException("Пользователь с логином " + email + " уже существует");
        }
        String temporary = generator.generate();
        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setFullName(r.fullName().trim());
        user.setPasswordHash(encoder.encode(temporary));
        user.setMustChangePassword(true);
        user.setActive(true);
        user.setRoles(new HashSet<>(r.roles()));
        UserAccount saved = users.saveAndFlush(user);
        audit.record(AuditType.USER_CREATED, ENTITY, saved.getId(), "Создан пользователь " + email + " " + saved.getRoles());
        return new UserWithPasswordResponse(UserResponse.from(saved), temporary);
    }

    @Transactional
    public UserResponse update(UUID id, UserUpdateRequest r) {
        UserAccount user = load(id);
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (!email.equals(user.getEmail()) && users.existsByEmail(email)) {
            throw new ConflictException("Пользователь с логином " + email + " уже существует");
        }
        boolean losesAdmin = user.hasRole(Role.ADMIN) && user.isActive()
                && (!r.roles().contains(Role.ADMIN) || !Boolean.TRUE.equals(r.active()));
        if (losesAdmin) {
            if (CurrentUser.get().map(u -> u.id().equals(id)).orElse(false)) {
                throw new ConflictException("SELF_LOCKOUT",
                        "Нельзя отключить себя или снять с себя роль администратора");
            }
            if (adminCount() <= 1) {
                throw new ConflictException("LAST_ADMIN", "Нельзя отключить или понизить последнего администратора");
            }
        }
        boolean wasActive = user.isActive();
        user.setEmail(email);
        user.setFullName(r.fullName().trim());
        user.setRoles(new HashSet<>(r.roles()));
        user.setActive(Boolean.TRUE.equals(r.active()));
        user.touch();
        UserAccount saved = users.saveAndFlush(user);
        if (wasActive && !saved.isActive()) {
            authService.revokeAllSessions(id);
        }
        audit.record(AuditType.USER_UPDATED, ENTITY, id, "Изменён пользователь " + email + " " + saved.getRoles()
                + (saved.isActive() ? "" : " (отключён)"));
        return UserResponse.from(saved);
    }

    @Transactional
    public UserWithPasswordResponse resetPassword(UUID id) {
        UserAccount user = load(id);
        String temporary = generator.generate();
        user.setPasswordHash(encoder.encode(temporary));
        user.setMustChangePassword(true);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.touch();
        users.saveAndFlush(user);
        authService.revokeAllSessions(id);
        audit.record(AuditType.USER_PASSWORD_RESET, ENTITY, id, "Сброшен пароль пользователя " + user.getEmail());
        return new UserWithPasswordResponse(UserResponse.from(user), temporary);
    }

    private long adminCount() {
        return users.findAll().stream().filter(u -> u.isActive() && u.hasRole(Role.ADMIN)).count();
    }

    private UserAccount load(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
