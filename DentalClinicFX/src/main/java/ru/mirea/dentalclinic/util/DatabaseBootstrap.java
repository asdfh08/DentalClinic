package ru.mirea.dentalclinic.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import ru.mirea.dentalclinic.exception.DataAccessException;

/** Однократное обновление заполненной базы при запуске приложения. */
public final class DatabaseBootstrap {
    private DatabaseBootstrap() {}

    public static void initialize(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try {
            try (Statement statement = connection.createStatement()) {
                // Сериализация параллельных запусков обеих версий приложения.
                statement.execute("SELECT pg_advisory_xact_lock(204004005)");
                statement.execute("CREATE TABLE IF NOT EXISTS app_migrations "
                        + "(version INTEGER PRIMARY KEY, applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            }
            applyMigration(connection, 5, "/db/migration_004_branches.sql");
            applyMigration(connection, 6, "/db/migration_005_assign_branches.sql");
            applyMigration(connection, 7, "/db/migration_006_seed_branches.sql");
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static void applyMigration(Connection connection, int version, String resource) throws SQLException {
        try (PreparedStatement check = connection.prepareStatement(
                "SELECT 1 FROM app_migrations WHERE version = ?")) {
            check.setInt(1, version);
            try (ResultSet result = check.executeQuery()) {
                if (result.next()) return;
            }
        }
        try (InputStream input = DatabaseBootstrap.class.getResourceAsStream(resource)) {
            if (input == null) throw new DataAccessException("не найден встроенный скрипт обновления базы");
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
        } catch (IOException e) {
            throw new DataAccessException("не удалось прочитать обновление базы", e);
        }
        try (PreparedStatement mark = connection.prepareStatement(
                "INSERT INTO app_migrations(version) VALUES (?)")) {
            mark.setInt(1, version);
            mark.executeUpdate();
        }
    }
}
