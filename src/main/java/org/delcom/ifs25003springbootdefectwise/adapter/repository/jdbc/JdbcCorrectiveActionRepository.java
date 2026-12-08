package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.CorrectiveAction;
import org.delcom.ifs25003springbootdefectwise.domain.enums.CorrectiveActionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.repository.CorrectiveActionRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcCorrectiveActionRepository implements CorrectiveActionRepository {

    private final JdbcHelper jdbc;

    public JdbcCorrectiveActionRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CorrectiveAction> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM corrective_actions WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public List<CorrectiveAction> findAll() {
        return jdbc.queryList("SELECT * FROM corrective_actions ORDER BY id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public List<CorrectiveAction> findByInspectionId(Integer inspectionId) {
        return jdbc.queryList("SELECT * FROM corrective_actions WHERE inspection_id = ? ORDER BY id DESC",
                ps -> ps.setInt(1, inspectionId), this::mapRow);
    }

    @Override
    public List<CorrectiveAction> findByAssignedTo(Integer userId) {
        return jdbc.queryList("SELECT * FROM corrective_actions WHERE assigned_to = ? ORDER BY due_date ASC, id DESC",
                ps -> ps.setInt(1, userId), this::mapRow);
    }

    @Override
    public List<CorrectiveAction> findByStatus(CorrectiveActionStatus status) {
        return jdbc.queryList("SELECT * FROM corrective_actions WHERE status = ? ORDER BY due_date ASC, id DESC",
                ps -> ps.setString(1, status.name()), this::mapRow);
    }

    @Override
    public CorrectiveAction save(CorrectiveAction a) {
        LocalDateTime now = LocalDateTime.now();
        if (a.id() == null) {
            LocalDateTime created = a.createdAt() != null ? a.createdAt() : now;
            LocalDateTime updated = a.updatedAt() != null ? a.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO corrective_actions (inspection_id, finding_id, title, description, action_plan,
                        assigned_to, due_date, status, completion_notes, verification_notes,
                        created_by, verified_by, verified_at, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setInt(1, a.inspectionId());
                        JdbcHelper.setNullableInt(ps, 2, a.findingId());
                        ps.setString(3, a.title());
                        ps.setString(4, a.description());
                        ps.setString(5, a.actionPlan());
                        ps.setInt(6, a.assignedTo());
                        ps.setDate(7, JdbcHelper.toDate(a.dueDate()));
                        ps.setString(8, a.status().name());
                        ps.setString(9, a.completionNotes());
                        ps.setString(10, a.verificationNotes());
                        ps.setInt(11, a.createdBy());
                        JdbcHelper.setNullableInt(ps, 12, a.verifiedBy());
                        ps.setTimestamp(13, JdbcHelper.toTimestamp(a.verifiedAt()));
                        ps.setTimestamp(14, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(15, JdbcHelper.toTimestamp(updated));
                    });
            return new CorrectiveAction(id, a.inspectionId(), a.findingId(), a.title(), a.description(), a.actionPlan(),
                    a.assignedTo(), a.dueDate(), a.status(), a.completionNotes(), a.verificationNotes(),
                    a.createdBy(), a.verifiedBy(), a.verifiedAt(), created, updated);
        }
        LocalDateTime updated = a.updatedAt() != null ? a.updatedAt() : now;
        jdbc.update(
                """
                UPDATE corrective_actions SET title = ?, description = ?, action_plan = ?, assigned_to = ?,
                due_date = ?, status = ?, completion_notes = ?, verification_notes = ?,
                verified_by = ?, verified_at = ?, updated_at = ? WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, a.title());
                    ps.setString(2, a.description());
                    ps.setString(3, a.actionPlan());
                    ps.setInt(4, a.assignedTo());
                    ps.setDate(5, JdbcHelper.toDate(a.dueDate()));
                    ps.setString(6, a.status().name());
                    ps.setString(7, a.completionNotes());
                    ps.setString(8, a.verificationNotes());
                    JdbcHelper.setNullableInt(ps, 9, a.verifiedBy());
                    ps.setTimestamp(10, JdbcHelper.toTimestamp(a.verifiedAt()));
                    ps.setTimestamp(11, JdbcHelper.toTimestamp(updated));
                    ps.setInt(12, a.id());
                });
        return new CorrectiveAction(a.id(), a.inspectionId(), a.findingId(), a.title(), a.description(), a.actionPlan(),
                a.assignedTo(), a.dueDate(), a.status(), a.completionNotes(), a.verificationNotes(),
                a.createdBy(), a.verifiedBy(), a.verifiedAt(), a.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM corrective_actions WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private CorrectiveAction mapRow(ResultSet rs) throws SQLException {
        return new CorrectiveAction(
                rs.getInt("id"),
                rs.getInt("inspection_id"),
                JdbcHelper.getNullableInt(rs, "finding_id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("action_plan"),
                rs.getInt("assigned_to"),
                JdbcHelper.toLocalDate(rs.getDate("due_date")),
                CorrectiveActionStatus.valueOf(rs.getString("status")),
                rs.getString("completion_notes"),
                rs.getString("verification_notes"),
                rs.getInt("created_by"),
                JdbcHelper.getNullableInt(rs, "verified_by"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("verified_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
