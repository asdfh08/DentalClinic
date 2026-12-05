package ru.mirea.dentalclinic.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ru.mirea.dentalclinic.error.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тест политики паролей и генератора временных паролей. */
class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void strongPasswordIsAccepted() {
        assertDoesNotThrow(() -> policy.validate("N3w-Strong-Pass!2026", "user@example.org"));
    }

    @Test
    void shortPasswordIsRejected() {
        assertThrows(BadRequestException.class, () -> policy.validate("Ab1!", "user@example.org"));
    }

    @Test
    void passwordWithoutDigitOrSpecialIsRejected() {
        assertFalse(policy.violations("OnlyLettersHere", "user@example.org").isEmpty());
        assertFalse(policy.violations("alllowercase123!", "user@example.org").isEmpty());
    }

    @Test
    void passwordContainingLoginIsRejected() {
        assertTrue(policy.violations("Ivanov-Secret-1!", "ivanov@example.org").stream()
                .anyMatch(v -> v.contains("логин")));
    }

    @Test
    void hiddenCommonSequencesAreRejectedEvenWithAllCharacterClasses() {
        for (String weak : new String[]{"Qwerty-819!Ab", "Clinic123456!", "Password-91!A", "AdminSecure91!"}) {
            assertTrue(policy.violations(weak, "user@example.org").stream()
                    .anyMatch(v -> v.contains("последовательность")));
        }
    }

    @Test
    void cyrillicAndOrdinarySpecialCharactersAreAccepted() {
        assertDoesNotThrow(() -> policy.validate("Клиника!Врач78", "admin@example.org"));
        assertDoesNotThrow(() -> policy.validate("Clinic!Garden78", "admin@example.org"));
    }

    @Test
    void passwordMustFitBcryptUtf8Limit() {
        assertDoesNotThrow(() -> policy.validate("Aa1!" + "b".repeat(68), "user@example.org"));
        assertTrue(policy.violations("Aa1!" + "b".repeat(69), "user@example.org").stream()
                .anyMatch(v -> v.contains("UTF-8")));
        assertTrue(policy.violations("Aa1!" + "я".repeat(35), "user@example.org").stream()
                .anyMatch(v -> v.contains("UTF-8")));
    }

    @Test
    void acceptedPasswordsCanBeEncodedAndVerifiedWithBcrypt() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        for (String password : new String[]{"Clinic!Garden78", "Клиника!Врач78", "Aa1!" + "b".repeat(68)}) {
            policy.validate(password, "user@example.org");
            String hash = encoder.encode(password);
            assertTrue(encoder.matches(password, hash));
            assertFalse(encoder.matches("Wrong!Clinic78", hash));
        }
    }

    @Test
    void whitespaceAloneIsNotASpecialCharacter() {
        assertTrue(policy.violations("Clinic Garden78", "user@example.org").stream()
                .anyMatch(v -> v.contains("специальный символ")));
    }

    @Test
    void generatedTemporaryPasswordsSatisfyPolicy() {
        TemporaryPasswordGenerator generator = new TemporaryPasswordGenerator();
        for (int i = 0; i < 200; i++) {
            String password = generator.generate();
            assertTrue(policy.violations(password, "someone@example.org").isEmpty(), "Нарушена политика: " + password);
        }
    }
}
