package ru.mirea.dentalclinic.repository;

import ru.mirea.dentalclinic.model.Dentist;
import ru.mirea.dentalclinic.model.Specialization;
import ru.mirea.dentalclinic.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Слой Repository для таблицы dentists (врачи-стоматологи).
 * Специализация хранится в базе как русское название константы {@link Specialization}.
 */
public class DentistRepository extends AbstractRepository implements CrudRepository<Dentist> {

    private static final String COLUMNS = "id, full_name, phone, specialization, cabinet, branch_id, (SELECT name || ' - ' || address FROM branches WHERE branches.id = dentists.branch_id) AS branch_name";

    @Override
    protected String tableName() {
        return "dentists";
    }

    @Override
    public int save(Dentist dentist) {
        String sql = "INSERT INTO dentists (full_name, phone, specialization, cabinet, branch_id) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, dentist.getFullName());
            statement.setString(2, dentist.getPhone());
            statement.setString(3, dentist.getSpecialization().getTitle());
            statement.setInt(4, dentist.getCabinet());
            statement.setObject(5, dentist.getBranchId(), java.sql.Types.INTEGER);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    dentist.setId(keys.getInt(1));
                }
            }
            return dentist.getId();
        } catch (SQLException e) {
            throw translate(e, "сохранить врача");
        }
    }

    @Override
    public Optional<Dentist> findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM dentists WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw translate(e, "получить врача по ID");
        }
    }

    @Override
    public List<Dentist> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM dentists ORDER BY full_name";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<Dentist> dentists = new ArrayList<>();
            while (resultSet.next()) {
                dentists.add(map(resultSet));
            }
            return dentists;
        } catch (SQLException e) {
            throw translate(e, "получить список врачей");
        }
    }

    @Override
    public boolean update(Dentist dentist) {
        String sql = "UPDATE dentists SET full_name = ?, phone = ?, specialization = ?, cabinet = ?, branch_id = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, dentist.getFullName());
            statement.setString(2, dentist.getPhone());
            statement.setString(3, dentist.getSpecialization().getTitle());
            statement.setInt(4, dentist.getCabinet());
            statement.setObject(5, dentist.getBranchId(), java.sql.Types.INTEGER);
            statement.setInt(6, dentist.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "обновить врача");
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM dentists WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "удалить врача");
        }
    }

    /** Поиск по части ФИО (параметризованный LIKE, без склейки строк). */
    public List<Dentist> findByNameLike(String part) {
        String sql = "SELECT " + COLUMNS + " FROM dentists WHERE LOWER(full_name) LIKE ? ORDER BY full_name";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + part.toLowerCase() + "%");
            List<Dentist> dentists = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    dentists.add(map(resultSet));
                }
            }
            return dentists;
        } catch (SQLException e) {
            throw translate(e, "найти врачей по ФИО");
        }
    }

    private Dentist map(ResultSet resultSet) throws SQLException {
        Dentist dentist = new Dentist(
                resultSet.getInt("id"),
                resultSet.getString("full_name"),
                resultSet.getString("phone"),
                Specialization.fromDatabase(resultSet.getString("specialization")),
                resultSet.getInt("cabinet")
        );
        dentist.setBranchId((Integer) resultSet.getObject("branch_id"));
        String branch = resultSet.getString("branch_name");
        if (branch != null) dentist.setBranchName(branch);
        return dentist;
    }
}
