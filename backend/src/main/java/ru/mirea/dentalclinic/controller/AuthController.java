package ru.mirea.dentalclinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.dto.AuthResponse;
import ru.mirea.dentalclinic.dto.ChangePasswordRequest;
import ru.mirea.dentalclinic.dto.LoginRequest;
import ru.mirea.dentalclinic.dto.RefreshRequest;
import ru.mirea.dentalclinic.dto.UserResponse;
import ru.mirea.dentalclinic.repository.UserAccountRepository;
import ru.mirea.dentalclinic.error.NotFoundException;
import ru.mirea.dentalclinic.security.Access;
import ru.mirea.dentalclinic.security.CurrentUser;
import ru.mirea.dentalclinic.service.AuthService;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Авторизация")
public class AuthController {

    private static final String COOKIE = "refresh_token";

    private final AuthService authService;
    private final UserAccountRepository users;
    private final AppProperties props;

    public AuthController(AuthService authService, UserAccountRepository users, AppProperties props) {
        this.authService = authService;
        this.users = users;
        this.props = props;
    }

    @Operation(summary = "Вход по логину и паролю")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        AuthResponse response = authService.login(request.email(), request.password(),
                http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
        return withCookie(response);
    }

    @Operation(summary = "Обновление access JWT по refresh-токену (тело запроса или HttpOnly-cookie)")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody(required = false) RefreshRequest body,
                                                @CookieValue(name = COOKIE, required = false) String cookie,
                                                HttpServletRequest http) {
        String token = body != null && body.refreshToken() != null && !body.refreshToken().isBlank()
                ? body.refreshToken() : cookie;
        AuthResponse response = authService.refresh(token, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
        return withCookie(response);
    }

    @Operation(summary = "Выход: отзыв refresh-сессии")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody(required = false) RefreshRequest body,
                                       @CookieValue(name = COOKIE, required = false) String cookie) {
        String token = body != null && body.refreshToken() != null && !body.refreshToken().isBlank()
                ? body.refreshToken() : cookie;
        authService.logout(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @Operation(summary = "Данные текущего пользователя")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UserResponse me() {
        return users.findById(CurrentUser.require().id()).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    @Operation(summary = "Смена пароля (обязательна после выдачи временного пароля)")
    @PostMapping("/change-password")
    @PreAuthorize(Access.READ)
    public ResponseEntity<AuthResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                       HttpServletRequest http) {
        AuthResponse response = authService.changePassword(CurrentUser.require().id(), request.currentPassword(),
                request.newPassword(), http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
        return withCookie(response);
    }

    private ResponseEntity<AuthResponse> withCookie(AuthResponse response) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookie(response.refreshToken(), Duration.ofDays(props.jwt().refreshDays())).toString())
                .body(response);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
    }
}
