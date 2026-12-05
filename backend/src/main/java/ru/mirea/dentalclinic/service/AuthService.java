package ru.mirea.dentalclinic.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.domain.AuditType;
import ru.mirea.dentalclinic.domain.RefreshSession;
import ru.mirea.dentalclinic.domain.UserAccount;
import ru.mirea.dentalclinic.dto.AuthResponse;
import ru.mirea.dentalclinic.dto.UserResponse;
import ru.mirea.dentalclinic.error.ApiException;
import ru.mirea.dentalclinic.error.BadRequestException;
import ru.mirea.dentalclinic.error.ForbiddenException;
import ru.mirea.dentalclinic.error.TooManyRequestsException;
import ru.mirea.dentalclinic.error.UnauthorizedException;
import ru.mirea.dentalclinic.repository.RefreshSessionRepository;
import ru.mirea.dentalclinic.repository.UserAccountRepository;
import ru.mirea.dentalclinic.security.JwtService;
import ru.mirea.dentalclinic.security.PasswordPolicy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Вход, refresh-сессии, выход и смена пароля.
 * Методы с noRollbackFor сохраняют счётчик неудачных попыток и отзыв сессий даже при ошибке ответа.
 */
@Service
public class AuthService {

    private static final String ENTITY = "User";
    private static final String GENERIC_LOGIN_ERROR = "Неверный логин или пароль";

    private final UserAccountRepository users;
    private final RefreshSessionRepository sessions;
    private final PasswordEncoder encoder;
    private final PasswordPolicy passwordPolicy;
    private final JwtService jwt;
    private final AuditService audit;
    private final AppProperties props;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    /** Хэш-«пустышка»: выравнивает время ответа для несуществующих логинов. */
    private final String dummyHash;

    public AuthService(UserAccountRepository users, RefreshSessionRepository sessions, PasswordEncoder encoder,
                       PasswordPolicy passwordPolicy, JwtService jwt, AuditService audit, AppProperties props,
                       Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.passwordPolicy = passwordPolicy;
        this.jwt = jwt;
        this.audit = audit;
        this.props = props;
        this.clock = clock;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse login(String email, String password, String userAgent, String ip) {
        String login = email.trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        UserAccount user = users.findByEmail(login).orElse(null);

        if (user == null) {
            encoder.matches(password, dummyHash);
            audit.recordAs(null, login, AuditType.LOGIN_FAILED, ENTITY, null, "Вход с неизвестным логином");
            throw new UnauthorizedException("INVALID_CREDENTIALS", GENERIC_LOGIN_ERROR);
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            audit.recordAs(user.getId(), login, AuditType.LOGIN_FAILED, ENTITY, user.getId(),
                    "Попытка входа в заблокированную учётную запись");
            throw new TooManyRequestsException("Слишком много неудачных попыток входа. Повторите позже");
        }
        if (!encoder.matches(password, user.getPasswordHash())) {
            registerFailure(user, now);
            throw new UnauthorizedException("INVALID_CREDENTIALS", GENERIC_LOGIN_ERROR);
        }
        if (!user.isActive()) {
            audit.recordAs(user.getId(), login, AuditType.LOGIN_FAILED, ENTITY, user.getId(),
                    "Вход в отключённую учётную запись");
            throw new ForbiddenException("ACCOUNT_DISABLED", "Учётная запись отключена администратором");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        users.save(user);
        sessions.deleteExpiredBefore(now.minus(Duration.ofDays(7)));
        audit.recordAs(user.getId(), login, AuditType.LOGIN_SUCCESS, ENTITY, user.getId(), "Успешный вход");
        return issueTokens(user, userAgent, ip);
    }

    /** Обновление access JWT по refresh-токену с ротацией и обнаружением повторного использования. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(String rawToken, String userAgent, String ip) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh-токен не передан");
        }
        Instant now = clock.instant();
        RefreshSession session = sessions.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Недействительный refresh-токен"));
        UserAccount user = users.findById(session.getUserId()).orElse(null);

        if (session.isRevoked()) {
            // Повторное использование уже отозванного токена: считаем его украденным и закрываем все сессии.
            revokeAll(session.getUserId(), now);
            audit.recordAs(session.getUserId(), user == null ? "unknown" : user.getEmail(),
                    AuditType.SESSION_REUSE_DETECTED, ENTITY, session.getUserId(),
                    "Повторное использование отозванного refresh-токена, все сессии закрыты");
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Сессия отозвана. Войдите заново");
        }
        if (session.getExpiresAt().isBefore(now) || user == null || !user.isActive()) {
            session.revoke(now);
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Сессия истекла. Войдите заново");
        }
        session.revoke(now);
        audit.recordAs(user.getId(), user.getEmail(), AuditType.TOKEN_REFRESHED, ENTITY, user.getId(),
                "Обновлён access-токен");
        return issueTokens(user, userAgent, ip);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        sessions.findByTokenHash(hash(rawToken)).ifPresent(session -> {
            session.revoke(clock.instant());
            users.findById(session.getUserId()).ifPresent(u ->
                    audit.recordAs(u.getId(), u.getEmail(), AuditType.LOGOUT, ENTITY, u.getId(), "Выход из системы"));
        });
    }

    @Transactional
    public AuthResponse changePassword(UUID userId, String currentPassword, String newPassword,
                                       String userAgent, String ip) {
        UserAccount user = users.findById(userId).orElseThrow(() -> new UnauthorizedException("Требуется авторизация"));
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("INVALID_CURRENT_PASSWORD", "Текущий пароль указан неверно");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BadRequestException("SAME_PASSWORD", "Новый пароль должен отличаться от текущего");
        }
        passwordPolicy.validate(newPassword, user.getEmail());
        user.setPasswordHash(encoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        revokeAll(userId, clock.instant());
        audit.recordAs(user.getId(), user.getEmail(), AuditType.PASSWORD_CHANGED, ENTITY, user.getId(), "Пароль изменён");
        return issueTokens(user, userAgent, ip);
    }

    @Transactional
    public void revokeAllSessions(UUID userId) {
        revokeAll(userId, clock.instant());
    }

    private void registerFailure(UserAccount user, Instant now) {
        int attempts = user.getFailedAttempts() + 1;
        String description = "Неверный пароль (попытка " + attempts + ")";
        if (attempts >= props.security().maxFailedAttempts()) {
            user.setLockedUntil(now.plus(Duration.ofMinutes(props.security().lockMinutes())));
            user.setFailedAttempts(0);
            description = "Неверный пароль, учётная запись заблокирована на "
                    + props.security().lockMinutes() + " мин";
        } else {
            user.setFailedAttempts(attempts);
        }
        users.save(user);
        audit.recordAs(user.getId(), user.getEmail(), AuditType.LOGIN_FAILED, ENTITY, user.getId(), description);
    }

    private void revokeAll(UUID userId, Instant now) {
        List<RefreshSession> active = sessions.findByUserIdAndRevokedAtIsNull(userId);
        active.forEach(s -> s.revoke(now));
    }

    private AuthResponse issueTokens(UserAccount user, String userAgent, String ip) {
        Instant now = clock.instant();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.save(new RefreshSession(user.getId(), hash(refreshToken), now,
                now.plus(Duration.ofDays(props.jwt().refreshDays())), userAgent, ip));
        return new AuthResponse(jwt.createAccessToken(user), "Bearer", jwt.accessTtlSeconds(), refreshToken,
                user.isMustChangePassword(), UserResponse.from(user));
    }

    static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }
}
