package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Укажите логин") @Size(max = 255, message = "Логин слишком длинный") String email,
        @NotBlank(message = "Укажите пароль") @Size(max = 100, message = "Пароль слишком длинный") String password) {
}
