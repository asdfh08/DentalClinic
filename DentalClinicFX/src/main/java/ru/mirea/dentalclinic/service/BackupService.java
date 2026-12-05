package ru.mirea.dentalclinic.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.mirea.dentalclinic.util.DatabaseManager;
import ru.mirea.dentalclinic.exception.DataAccessException;
import java.nio.file.*;
import java.io.IOException;
import java.sql.*;
import java.time.Instant;
import java.util.*;

/** Согласованная копия всех четырёх таблиц. Запись файла выполняется через временный файл. */
public class BackupService {
    public void save(Path destination) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("format", "DentalClinic-backup-v1");
        snapshot.put("savedAt", Instant.now().toString());
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setReadOnly(true);
            connection.setAutoCommit(false);
            try {
                for (String table : List.of("branches", "patients", "dentists", "appointments")) {
                    List<Map<String, Object>> rows = new ArrayList<>();
                    try (Statement statement = connection.createStatement();
                         ResultSet result = statement.executeQuery("SELECT * FROM " + table + " ORDER BY id")) {
                        ResultSetMetaData meta = result.getMetaData();
                        while (result.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int column = 1; column <= meta.getColumnCount(); column++)
                                row.put(meta.getColumnName(column), result.getString(column));
                            rows.add(row);
                        }
                    }
                    snapshot.put(table, rows);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("не удалось прочитать данные для копии: " + e.getMessage(), e);
        }

        Path temporary = null;
        try {
            Path target = destination.toAbsolutePath();
            temporary = Files.createTempFile(target.getParent(), ".dental-backup-", ".tmp");
            new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), snapshot);
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataAccessException("не удалось сохранить файл копии: " + e.getMessage(), e);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (IOException ignored) { /* Основная операция уже завершена. */ }
            }
        }
    }
}
