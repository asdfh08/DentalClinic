package ru.mirea.dentalclinic.repository;

import ru.mirea.dentalclinic.model.Branch;
import ru.mirea.dentalclinic.util.DatabaseManager;
import java.sql.*;
import java.util.*;

public class BranchRepository extends AbstractRepository {
    @Override protected String tableName() { return "branches"; }

    public List<Branch> findAll() {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT * FROM branches ORDER BY name");
             ResultSet r = s.executeQuery()) {
            List<Branch> result = new ArrayList<>();
            while (r.next()) result.add(new Branch(r.getInt("id"), r.getString("name"),
                    r.getString("address"), r.getString("phone")));
            return result;
        } catch (SQLException e) { throw translate(e, "загрузить филиалы"); }
    }

    public boolean deleteById(int id) {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement s = c.prepareStatement("DELETE FROM branches WHERE id = ?")) {
            s.setInt(1, id);
            return s.executeUpdate() > 0;
        } catch (SQLException e) { throw translate(e, "удалить филиал"); }
    }

    public Branch save(String name, String address, String phone) {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement s = c.prepareStatement(
                     "INSERT INTO branches(name,address,phone) VALUES (?,?,?) RETURNING id")) {
            s.setString(1, name);
            s.setString(2, address);
            s.setString(3, phone);
            try (ResultSet r = s.executeQuery()) {
                r.next();
                return new Branch(r.getInt(1), name, address, phone);
            }
        } catch (SQLException e) { throw translate(e, "сохранить филиал"); }
    }
}
