package ru.mirea.dentalclinic.fx;

import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;
import ru.mirea.dentalclinic.util.Formats;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Единый формат даты ДД.ММ.ГГГГ во всех DatePicker приложения,
 * независимо от языковых настроек компьютера.
 */
public final class DatePickers {

    private DatePickers() {
    }

    public static void useDayMonthYear(DatePicker picker) {
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : Formats.date(date);
            }

            @Override
            public LocalDate fromString(String text) {
                return parseOrNull(text);
            }
        });
    }

    /** Дата из строки ДД.ММ.ГГГГ; null — если строка пустая или дата указана неверно. */
    public static LocalDate parseOrNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), java.time.format.DateTimeFormatter.ofPattern("dd.MM.uuuu")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
