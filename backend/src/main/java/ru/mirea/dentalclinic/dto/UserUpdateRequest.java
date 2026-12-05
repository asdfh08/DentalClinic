package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mirea.dentalclinic.domain.Role;

import java.util.Set;

public record UserUpdateRequest(
        @NotBlank(message = "Укажите логин (e-mail)") @Email(message = "Логин должен быть e-mail") @Size(max = 255) String email,
        @NotBlank(message = "Укажите имя") @Size(min = 3, max = 120, message = "Имя: от 3 до 120 символов") String fullName,
        @NotEmpty(message = "Укажите хотя бы одну роль") Set<Role> roles,
        @NotNull(message = "Укажите признак активности") Boolean active) {
}
