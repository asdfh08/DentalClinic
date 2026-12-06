package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ru.mirea.dentalclinic.domain.AppointmentStatus;
import ru.mirea.dentalclinic.domain.ProcedureType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * Тело запроса создания (POST) и изменения (PUT) записи.
 * При изменении обязательно поле version (оптимистичная блокировка).
 */
public record AppointmentRequest(
        @Size(max = 32, message = "Код: не более 32 символов")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Код: латинские буквы, цифры, . _ -") String code,
        @NotBlank(message = "Укажите ФИО пациента") @Size(min = 3, max = 120, message = "ФИО: от 3 до 120 символов") String patientFullName,
        @NotBlank(message = "Укажите телефон пациента") @Size(max = 30, message = "Телефон слишком длинный") String patientPhone,
        @Email(message = "Некорректный e-mail") @Size(max = 120, message = "E-mail: не более 120 символов") String patientEmail,
        @NotNull(message = "Укажите врача") UUID dentistId,
        @NotNull(message = "Укажите дату и время приёма") LocalDateTime appointmentTime,
        @NotNull(message = "Укажите тип процедуры") ProcedureType procedureType,
        AppointmentStatus status,
        @DecimalMin(value = "0.00", message = "Цена не может быть отрицательной")
        @DecimalMax(value = "500000.00", message = "Цена: не более 500000")
        @Digits(integer = 6, fraction = 2, message = "Цена: не более 2 знаков после запятой") BigDecimal price,
        Boolean firstVisit,
        @Size(max = 500, message = "Жалоба: не более 500 символов") String complaint,
        @Size(max = 10, message = "Не более 10 тегов") Set<@Size(min = 1, max = 40, message = "Тег: от 1 до 40 символов") String> tags,
        Long version) {
}
