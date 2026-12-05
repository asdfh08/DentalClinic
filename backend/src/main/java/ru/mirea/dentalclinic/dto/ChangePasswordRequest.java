package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Укажите текущий пароль") @Size(max = 100) String currentPassword,
        @NotBlank(message = "Укажите новый пароль") @Size(max = 100, message = "Пароль слишком длинный") String newPassword) {
}
