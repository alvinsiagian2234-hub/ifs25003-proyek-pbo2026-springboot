package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.repository.DefectCategoryRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcDefectCategoryRepository implements DefectCategoryRepository {

    private final JdbcHelper jdbc;

    public JdbcDefectCategoryRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<DefectCategory> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM defect_categories WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public Optional<DefectCategory> findByCode(String code) {
        return jdbc.queryOne("SELECT * FROM defect_categories WHERE UPPER(code) = UPPER(?)",
                ps -> ps.setString(1, code), this::mapRow);
    }

    @Override
    public Optional<DefectCategory> findByName(String name) {
        return jdbc.queryOne("SELECT * FROM defect_categories WHERE LOWER(name) = LOWER(?)",
                ps -> ps.setString(1, name), this::mapRow);
    }

    @Override
    public List<DefectCategory> findAll() {
        return jdbc.queryList("SELECT * FROM defect_categories ORDER BY code ASC", ps -> {}, this::mapRow);
    }

    @Override
    public List<DefectCategory> findAllActive() {
        return jdbc.queryList("SELECT * FROM defect_categories WHERE is_active = TRUE ORDER BY code ASC", ps -> {}, this::mapRow);
    }

    @Override
    public boolean isUsedInFindings(Integer categoryId) {
        return jdbc.queryOne("SELECT COUNT(*) FROM inspection_findings WHERE defect_category_id = ?",
                ps -> ps.setInt(1, categoryId), rs -> rs.getLong(1)).orElse(0L) > 0;
    }

    @Override
    public DefectCategory save(DefectCategory c) {
        LocalDateTime now = LocalDateTime.now();
        if (c.id() == null) {
            LocalDateTime created = c.createdAt() != null ? c.createdAt() : now;
            LocalDateTime updated = c.updatedAt() != null ? c.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO defect_categories (code, name, description, is_active, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setString(1, c.code());
                        ps.setString(2, c.name());
                        ps.setString(3, c.description());
                        ps.setBoolean(4, c.active());
                        ps.setTimestamp(5, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(6, JdbcHelper.toTimestamp(updated));
                    });
            return new DefectCategory(id, c.code(), c.name(), c.description(), c.active(), created, updated);
        }
        LocalDateTime updated = c.updatedAt() != null ? c.updatedAt() : now;
        jdbc.update(
                """
                UPDATE defect_categories SET code = ?, name = ?, description = ?, is_active = ?, updated_at = ?
                WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, c.code());
                    ps.setString(2, c.name());
                    ps.setString(3, c.description());
                    ps.setBoolean(4, c.active());
                    ps.setTimestamp(5, JdbcHelper.toTimestamp(updated));
                    ps.setInt(6, c.id());
                });
        return new DefectCategory(c.id(), c.code(), c.name(), c.description(), c.active(), c.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM defect_categories WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private DefectCategory mapRow(ResultSet rs) throws SQLException {
        return new DefectCategory(
                rs.getInt("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBoolean("is_active"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
