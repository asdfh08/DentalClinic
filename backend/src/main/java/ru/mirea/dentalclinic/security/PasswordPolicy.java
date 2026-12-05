package ru.mirea.dentalclinic.security;

import org.springframework.stereotype.Component;
import ru.mirea.dentalclinic.error.BadRequestException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Политика паролей: длина, классы символов, запрет логина и популярных паролей. */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 100;
    public static final int MAX_UTF8_BYTES = 72; // Ограничение BCrypt.
    private static final Set<String> COMMON = Set.of("password", "qwerty", "123456", "admin", "letmein", "welcome", "iloveyou");

    public List<String> violations(String password, String email) {
        List<String> result = new ArrayList<>();
        if (password == null || password.length() < MIN_LENGTH) {
            result.add("минимальная длина пароля — " + MIN_LENGTH + " символов");
            return result;
        }
        if (password.length() > MAX_LENGTH) {
            result.add("максимальная длина пароля — " + MAX_LENGTH + " символов");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8_BYTES) {
            result.add("пароль должен занимать не более " + MAX_UTF8_BYTES + " байт UTF-8 (кириллица занимает больше одного байта)");
        }
        if (password.codePoints().noneMatch(Character::isLowerCase)) {
            result.add("нужна хотя бы одна строчная буква");
        }
        if (password.codePoints().noneMatch(Character::isUpperCase)) {
            result.add("нужна хотя бы одна заглавная буква");
        }
        if (password.codePoints().noneMatch(Character::isDigit)) {
            result.add("нужна хотя бы одна цифра");
        }
        if (password.codePoints().noneMatch(c -> !Character.isLetterOrDigit(c)
                && !Character.isWhitespace(c) && !Character.isSpaceChar(c) && !Character.isISOControl(c))) {
            result.add("нужен хотя бы один специальный символ");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.stream().anyMatch(lower::contains)) {
            result.add("пароль содержит запрещённую простую последовательность (password, qwerty, 123456, admin, letmein, welcome, iloveyou)");
        }
        if (email != null && !email.isBlank()) {
            String local = email.toLowerCase(Locale.ROOT).split("@")[0];
            if (local.length() >= 3 && lower.contains(local)) {
                result.add("пароль не должен содержать логин");
            }
        }
        return result;
    }

    public void validate(String password, String email) {
        List<String> violations = violations(password, email);
        if (!violations.isEmpty()) {
            throw new BadRequestException("WEAK_PASSWORD", "Слабый пароль: " + String.join("; ", violations));
        }
    }
}
