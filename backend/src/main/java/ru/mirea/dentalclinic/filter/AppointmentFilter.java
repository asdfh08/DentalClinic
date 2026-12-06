package ru.mirea.dentalclinic.filter;

import org.springframework.format.annotation.DateTimeFormat;
import ru.mirea.dentalclinic.domain.AppointmentStatus;
import ru.mirea.dentalclinic.domain.UrgencyLevel;
import ru.mirea.dentalclinic.error.BadRequestException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Параметры поиска и фильтрации записей (query-параметры GET /api/appointments).
 *
 * @param q          свободный текстовый поиск (ФИО, телефон, e-mail, код, жалоба, врач)
 * @param dentistId  фильтр по справочнику (врач)
 * @param status     фильтр по статусу
 * @param firstVisit фильтр по логическому признаку «первичный приём»
 * @param urgency    фильтр по вычисляемому показателю
 * @param tag        фильтр по тегу
 * @param archive    активные / архивные / все (по умолчанию активные)
 * @param priceOp    операция сравнения для цены
 * @param priceValue значение цены для сравнения
 * @param dateFrom   приём не раньше этой даты
 * @param dateTo     приём не позже этой даты
 */
public record AppointmentFilter(
        String q,
        UUID dentistId,
        AppointmentStatus status,
        Boolean firstVisit,
        UrgencyLevel urgency,
        String tag,
        ArchiveMode archive,
        CompareOp priceOp,
        BigDecimal priceValue,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {

    public static AppointmentFilter empty() {
        return new AppointmentFilter(null, null, null, null, null, null, null, null, null, null, null);
    }

    public ArchiveMode archiveOrDefault() {
        return archive == null ? ArchiveMode.ACTIVE : archive;
    }

    public CompareOp priceOpOrDefault() {
        return priceOp == null ? CompareOp.EQ : priceOp;
    }

    /** Проверяет согласованность параметров. */
    public void validate() {
        if (priceOp != null && priceValue == null) {
            throw new BadRequestException("Для фильтра по цене нужно указать priceValue");
        }
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("dateFrom не может быть позже dateTo");
        }
        if (tag != null && tag.length() > 40) {
            throw new BadRequestException("Тег не может быть длиннее 40 символов");
        }
    }
}
