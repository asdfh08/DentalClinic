package ru.mirea.dentalclinic.dto;

import ru.mirea.dentalclinic.domain.Role;
import ru.mirea.dentalclinic.domain.UserAccount;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Данные пользователя. Хэш пароля никогда не возвращается. */
public record UserResponse(UUID id, String email, String fullName, Set<Role> roles, boolean active,
                           boolean mustChangePassword, Instant createdAt, Instant lastLoginAt) {

    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), new TreeSet<>(u.getRoles()),
                u.isActive(), u.isMustChangePassword(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
