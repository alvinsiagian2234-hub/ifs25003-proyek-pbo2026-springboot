package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class JdbcActivityLogRepository implements ActivityLogRepository {

    private final JdbcHelper jdbc;

    public JdbcActivityLogRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ActivityLog save(ActivityLog log) {
        LocalDateTime created = log.createdAt() != null ? log.createdAt() : LocalDateTime.now();
        Integer id = jdbc.insertAndReturnId(
                """
                INSERT INTO activity_logs (user_id, entity_type, entity_id, action, details, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                ps -> {
                    JdbcHelper.setNullableInt(ps, 1, log.userId());
                    ps.setString(2, log.entityType());
                    JdbcHelper.setNullableInt(ps, 3, log.entityId());
                    ps.setString(4, log.action());
                    ps.setString(5, log.details());
                    ps.setTimestamp(6, JdbcHelper.toTimestamp(created));
                });
        return new ActivityLog(id, log.userId(), log.entityType(), log.entityId(), log.action(), log.details(), created);
    }

    @Override
    public List<ActivityLog> findRecent(int limit) {
        return jdbc.queryList("SELECT * FROM activity_logs ORDER BY created_at DESC, id DESC LIMIT ?",
                ps -> ps.setInt(1, Math.max(1, limit)), this::mapRow);
    }

    private ActivityLog mapRow(ResultSet rs) throws SQLException {
        return new ActivityLog(
                rs.getInt("id"),
                JdbcHelper.getNullableInt(rs, "user_id"),
                rs.getString("entity_type"),
                JdbcHelper.getNullableInt(rs, "entity_id"),
                rs.getString("action"),
                rs.getString("details"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at"))
        );
    }
}
