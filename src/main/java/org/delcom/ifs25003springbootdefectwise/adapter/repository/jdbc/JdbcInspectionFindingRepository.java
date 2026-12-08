package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;
import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionFindingRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcInspectionFindingRepository implements InspectionFindingRepository {

    private final JdbcHelper jdbc;

    public JdbcInspectionFindingRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<InspectionFinding> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM inspection_findings WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public List<InspectionFinding> findAll() {
        return jdbc.queryList("SELECT * FROM inspection_findings ORDER BY id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public List<InspectionFinding> findByInspectionId(Integer inspectionId) {
        return jdbc.queryList("SELECT * FROM inspection_findings WHERE inspection_id = ? ORDER BY id ASC",
                ps -> ps.setInt(1, inspectionId), this::mapRow);
    }

    @Override
    public InspectionFinding save(InspectionFinding f) {
        LocalDateTime now = LocalDateTime.now();
        if (f.id() == null) {
            LocalDateTime created = f.createdAt() != null ? f.createdAt() : now;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO inspection_findings (inspection_id, defect_category_id, affected_quantity,
                        severity, description, evidence_path, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setInt(1, f.inspectionId());
                        ps.setInt(2, f.defectCategoryId());
                        ps.setInt(3, f.affectedQuantity());
                        ps.setString(4, f.severity().name());
                        ps.setString(5, f.description());
                        ps.setString(6, f.evidencePath());
                        ps.setTimestamp(7, JdbcHelper.toTimestamp(created));
                    });
            return new InspectionFinding(id, f.inspectionId(), f.defectCategoryId(), f.affectedQuantity(),
                    f.severity(), f.description(), f.evidencePath(), created);
        }
        jdbc.update(
                """
                UPDATE inspection_findings SET defect_category_id = ?, affected_quantity = ?,
                severity = ?, description = ?, evidence_path = ? WHERE id = ?
                """,
                ps -> {
                    ps.setInt(1, f.defectCategoryId());
                    ps.setInt(2, f.affectedQuantity());
                    ps.setString(3, f.severity().name());
                    ps.setString(4, f.description());
                    ps.setString(5, f.evidencePath());
                    ps.setInt(6, f.id());
                });
        return f;
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM inspection_findings WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    @Override
    public void deleteByInspectionId(Integer inspectionId) {
        jdbc.update("DELETE FROM inspection_findings WHERE inspection_id = ?", ps -> ps.setInt(1, inspectionId));
    }

    private InspectionFinding mapRow(ResultSet rs) throws SQLException {
        return new InspectionFinding(
                rs.getInt("id"),
                rs.getInt("inspection_id"),
                rs.getInt("defect_category_id"),
                rs.getInt("affected_quantity"),
                DefectSeverity.valueOf(rs.getString("severity")),
                rs.getString("description"),
                rs.getString("evidence_path"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at"))
        );
    }
}
