package ru.mirea.dentalclinic.service;

import ru.mirea.dentalclinic.exception.DataAccessException;
import ru.mirea.dentalclinic.exception.ValidationException;
import ru.mirea.dentalclinic.model.Appointment;
import ru.mirea.dentalclinic.util.Formats;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Экспорт текущего набора записей на приём (того, что сейчас показано в таблице
 * после поиска, фильтрации и сортировки) в файл .csv.
 *
 * Разделитель — точка с запятой, кодировка UTF-8 с BOM: такой файл
 * правильно открывается в Excel и LibreOffice с русскими буквами.
 * Путь к файлу передаёт контроллер — его выбирает пользователь в FileChooser.
 */
public class CsvExportService {

    private static final String SEPARATOR = ";";
    private static final char BOM = '﻿';

    private static final List<String> HEADERS = List.of(
            "ID", "Дата и время приёма", "Пациент", "Врач", "Процедура",
            "Длительность, мин", "Статус", "Стоимость, руб.", "Жалоба");

    /** Возвращает количество выгруженных записей. */
    public int exportAppointments(List<Appointment> appointments, Path file) {
        if (file == null) {
            throw new ValidationException("не выбран файл для сохранения");
        }
        if (appointments == null || appointments.isEmpty()) {
            throw new ValidationException("нет данных для экспорта: таблица пуста");
        }

        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(BOM);
            writer.write(String.join(SEPARATOR, HEADERS));
            writer.newLine();

            for (Appointment appointment : appointments) {
                writer.write(String.join(SEPARATOR,
                        String.valueOf(appointment.getId()),
                        Formats.dateTime(appointment.getAppointmentTime()),
                        escape(appointment.getPatientName()),
                        escape(appointment.getDentistName()),
                        escape(appointment.getProcedureType().getTitle()),
                        String.valueOf(appointment.getProcedureType().getDurationMinutes()),
                        escape(appointment.getStatus().getTitle()),
                        appointment.getPrice().toPlainString().replace('.', ','),
                        escape(appointment.getComplaint())));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DataAccessException("не удалось записать файл " + file.getFileName()
                    + ": " + e.getMessage(), e);
        }
        return appointments.size();
    }

    /** Значения с разделителем, кавычками или переводом строки заключаются в кавычки (правила CSV). */
    private String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needQuotes = value.contains(SEPARATOR) || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needQuotes ? "\"" + escaped + "\"" : escaped;
    }
}
