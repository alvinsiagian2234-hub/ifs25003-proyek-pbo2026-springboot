package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.repository.UserRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private final JdbcHelper jdbc;

    public JdbcUserRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM users WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbc.queryOne("SELECT * FROM users WHERE LOWER(username) = LOWER(?)",
                ps -> ps.setString(1, username), this::mapRow);
    }

    @Override
    public List<User> findByRole(UserRole role) {
        return jdbc.queryList("SELECT * FROM users WHERE role = ? ORDER BY full_name ASC",
                ps -> ps.setString(1, role.name()), this::mapRow);
    }

    @Override
    public List<User> findAll() {
        return jdbc.queryList("SELECT * FROM users ORDER BY id ASC", ps -> {}, this::mapRow);
    }

    @Override
    public User save(User u) {
        LocalDateTime now = LocalDateTime.now();
        if (u.id() == null) {
            LocalDateTime created = u.createdAt() != null ? u.createdAt() : now;
            LocalDateTime updated = u.updatedAt() != null ? u.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO users (username, password_hash, full_name, role, is_active, photo_path, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setString(1, u.username());
                        ps.setString(2, u.passwordHash());
                        ps.setString(3, u.fullName());
                        ps.setString(4, u.role().name());
                        ps.setBoolean(5, u.active());
                        ps.setString(6, u.photoPath());
                        ps.setTimestamp(7, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(8, JdbcHelper.toTimestamp(updated));
                    });
            return new User(id, u.username(), u.passwordHash(), u.fullName(), u.role(), u.active(), u.photoPath(), created, updated);
        }
        LocalDateTime updated = u.updatedAt() != null ? u.updatedAt() : now;
        jdbc.update(
                """
                UPDATE users SET username = ?, password_hash = ?, full_name = ?, role = ?,
                is_active = ?, photo_path = ?, updated_at = ? WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, u.username());
                    ps.setString(2, u.passwordHash());
                    ps.setString(3, u.fullName());
                    ps.setString(4, u.role().name());
                    ps.setBoolean(5, u.active());
                    ps.setString(6, u.photoPath());
                    ps.setTimestamp(7, JdbcHelper.toTimestamp(updated));
                    ps.setInt(8, u.id());
                });
        return new User(u.id(), u.username(), u.passwordHash(), u.fullName(), u.role(), u.active(), u.photoPath(), u.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM users WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                UserRole.valueOf(rs.getString("role")),
                rs.getBoolean("is_active"),
                rs.getString("photo_path"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
