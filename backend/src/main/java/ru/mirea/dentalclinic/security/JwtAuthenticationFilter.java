package ru.mirea.dentalclinic.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mirea.dentalclinic.domain.UserAccount;
import ru.mirea.dentalclinic.error.ApiErrorWriter;
import ru.mirea.dentalclinic.repository.UserAccountRepository;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Читает Bearer-токен, проверяет его и загружает пользователя из базы:
 * отключённый пользователь или пользователь с временным паролем не получают полного доступа.
 * Намеренно не помечен @Component: фильтр добавляется только в цепочку Spring Security.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final List<String> ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED =
            List.of("/api/auth/me", "/api/auth/change-password", "/api/auth/logout");

    private final JwtService jwtService;
    private final UserAccountRepository users;
    private final ApiErrorWriter errorWriter;

    public JwtAuthenticationFilter(JwtService jwtService, UserAccountRepository users, ApiErrorWriter errorWriter) {
        this.jwtService = jwtService;
        this.users = users;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                String subject = jwtService.parse(header.substring(7).trim()).getSubject();
                UserAccount user = users.findById(UUID.fromString(subject)).orElse(null);
                if (user != null && user.isActive()) {
                    if (user.isMustChangePassword() && !ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED.contains(request.getRequestURI())) {
                        errorWriter.write(request, response, HttpStatus.FORBIDDEN, "PASSWORD_CHANGE_REQUIRED",
                                "Необходимо сменить временный пароль (POST /api/auth/change-password)");
                        return;
                    }
                    AuthenticatedUser principal = new AuthenticatedUser(
                            user.getId(), user.getEmail(), user.getFullName(), user.getRoles());
                    List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList();
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(principal, null, authorities));
                }
            } catch (JwtException | IllegalArgumentException ex) {
                // Недействительный токен: остаёмся неаутентифицированными, entry point вернёт 401.
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
