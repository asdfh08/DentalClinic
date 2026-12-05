package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.Size;

/** Refresh-токен можно передать в теле или в HttpOnly-cookie refresh_token. */
public record RefreshRequest(@Size(max = 200, message = "Токен слишком длинный") String refreshToken) {
}
