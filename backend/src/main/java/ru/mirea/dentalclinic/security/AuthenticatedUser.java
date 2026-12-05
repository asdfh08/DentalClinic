package ru.mirea.dentalclinic.security;

import ru.mirea.dentalclinic.domain.Role;

import java.util.Set;
import java.util.UUID;

/** Текущий пользователь (principal в SecurityContext). */
public record AuthenticatedUser(UUID id, String email, String fullName, Set<Role> roles) {

    public boolean isAdmin() {
        return roles.contains(Role.ADMIN);
    }
}
