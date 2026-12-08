package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.AiAnalysis;
import org.delcom.ifs25003springbootdefectwise.domain.enums.AiAnalysisStatus;
import org.delcom.ifs25003springbootdefectwise.domain.repository.AiAnalysisRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcAiAnalysisRepository implements AiAnalysisRepository {

    private final JdbcHelper jdbc;

    public JdbcAiAnalysisRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<AiAnalysis> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM ai_analyses WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public List<AiAnalysis> findAll() {
        return jdbc.queryList("SELECT * FROM ai_analyses ORDER BY created_at DESC, id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public List<AiAnalysis> findByInspectionId(Integer inspectionId) {
        return jdbc.queryList("SELECT * FROM ai_analyses WHERE inspection_id = ? ORDER BY created_at DESC, id DESC",
                ps -> ps.setInt(1, inspectionId), this::mapRow);
    }

    @Override
    public AiAnalysis save(AiAnalysis a) {
        LocalDateTime now = LocalDateTime.now();
        if (a.id() == null) {
            LocalDateTime created = a.createdAt() != null ? a.createdAt() : now;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO ai_analyses (inspection_id, requested_by, reviewed_by, provider, model,
                        prompt_version, result_json, status, error_code, created_at, reviewed_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setInt(1, a.inspectionId());
                        ps.setInt(2, a.requestedBy());
                        JdbcHelper.setNullableInt(ps, 3, a.reviewedBy());
                        ps.setString(4, a.provider());
                        ps.setString(5, a.model());
                        ps.setString(6, a.promptVersion());
                        ps.setString(7, a.resultJson());
                        ps.setString(8, a.status().name());
                        ps.setString(9, a.errorCode());
                        ps.setTimestamp(10, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(11, JdbcHelper.toTimestamp(a.reviewedAt()));
                    });
            return new AiAnalysis(id, a.inspectionId(), a.requestedBy(), a.reviewedBy(), a.provider(), a.model(),
                    a.promptVersion(), a.resultJson(), a.status(), a.errorCode(), created, a.reviewedAt());
        }
        jdbc.update(
                """
                UPDATE ai_analyses SET reviewed_by = ?, result_json = ?, status = ?, error_code = ?, reviewed_at = ?
                WHERE id = ?
                """,
                ps -> {
                    JdbcHelper.setNullableInt(ps, 1, a.reviewedBy());
                    ps.setString(2, a.resultJson());
                    ps.setString(3, a.status().name());
                    ps.setString(4, a.errorCode());
                    ps.setTimestamp(5, JdbcHelper.toTimestamp(a.reviewedAt()));
                    ps.setInt(6, a.id());
                });
        return a;
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM ai_analyses WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private AiAnalysis mapRow(ResultSet rs) throws SQLException {
        return new AiAnalysis(
                rs.getInt("id"),
                rs.getInt("inspection_id"),
                rs.getInt("requested_by"),
                JdbcHelper.getNullableInt(rs, "reviewed_by"),
                rs.getString("provider"),
                rs.getString("model"),
                rs.getString("prompt_version"),
                rs.getString("result_json"),
                AiAnalysisStatus.valueOf(rs.getString("status")),
                rs.getString("error_code"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("reviewed_at"))
        );
    }
}
