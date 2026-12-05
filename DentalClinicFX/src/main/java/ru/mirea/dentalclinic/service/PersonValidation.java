package ru.mirea.dentalclinic.service;

import ru.mirea.dentalclinic.exception.ValidationException;
import java.util.Locale;

/** Общие проверки для консольного и графического интерфейса. */
public final class PersonValidation {
    private PersonValidation() {}

    public static String fullName(String input) {
        String name = input == null ? "" : input.strip().replaceAll("\\s+", " ");
        if (name.length() > 120 || !name.matches(
                "[\\p{L}]+(?:[-'][\\p{L}]+)*(?: [\\p{L}]+(?:[-'][\\p{L}]+)*){2}")) {
            throw new ValidationException("введите ФИО полностью: фамилию, имя и отчество. "
                    + "Допустимы буквы, пробелы, дефис и апостроф, максимум 120 символов");
        }
        return name;
    }

    public static String phone(String input) {
        String phone = input == null ? "" : input.replaceAll("[\\s()\\-]", "");
        if (phone.startsWith("8") && phone.length() == 11) phone = "+7" + phone.substring(1);
        if (!phone.matches("\\+?[0-9]{10,15}"))
            throw new ValidationException("телефон должен содержать от 10 до 15 цифр, например +79001234567");
        return phone;
    }

    public static String email(String input) {
        if (input == null || input.isBlank()) return null;
        String email = input.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 120 || !email.matches(
                "[a-z0-9]+(?:[._%+\\-][a-z0-9]+)*@[a-z0-9]+(?:[\\-][a-z0-9]+)*(?:\\.[a-z0-9]+(?:[\\-][a-z0-9]+)*)*\\.[a-z]{2,}"))
            throw new ValidationException("укажите корректный e-mail, например ivanov@example.ru, максимум 120 символов");
        return email;
    }
}
