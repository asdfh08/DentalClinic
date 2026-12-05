package ru.mirea.dentalclinic.dto;

/** Временный пароль показывается администратору один раз и нигде не сохраняется в открытом виде. */
public record UserWithPasswordResponse(UserResponse user, String temporaryPassword) {
}
