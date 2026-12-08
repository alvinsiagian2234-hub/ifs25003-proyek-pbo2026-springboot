package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcInspectionRepository implements InspectionRepository {

    private final JdbcHelper jdbc;

    public JdbcInspectionRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Inspection> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM inspections WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public List<Inspection> findAll() {
        return jdbc.queryList("SELECT * FROM inspections ORDER BY inspected_at DESC, id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public List<Inspection> findByBatchId(Integer batchId) {
        return jdbc.queryList("SELECT * FROM inspections WHERE batch_id = ? ORDER BY inspected_at DESC, id DESC",
                ps -> ps.setInt(1, batchId), this::mapRow);
    }

    @Override
    public long countByBatchId(Integer batchId) {
        return jdbc.queryOne("SELECT COUNT(*) FROM inspections WHERE batch_id = ?",
                ps -> ps.setInt(1, batchId), rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public List<Inspection> findFiltered(InspectionFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT i.* FROM inspections i
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendFilterClauses(sql, params, filter);
        sql.append(" ORDER BY i.inspected_at DESC, i.id DESC");
        return jdbc.queryList(sql.toString(), ps -> bindParams(ps, params), this::mapRow);
    }

    @Override
    public Inspection save(Inspection i) {
        LocalDateTime now = LocalDateTime.now();
        if (i.id() == null) {
            LocalDateTime inspectedAt = i.inspectedAt() != null ? i.inspectedAt() : now;
            LocalDateTime created = i.createdAt() != null ? i.createdAt() : now;
            LocalDateTime updated = i.updatedAt() != null ? i.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO inspections (batch_id, inspector_id, inspection_type, inspection_status,
                        inspected_quantity, accepted_quantity, rework_quantity, rejected_quantity,
                        notes, inspected_at, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setInt(1, i.batchId());
                        ps.setInt(2, i.inspectorId());
                        ps.setString(3, i.inspectionType().name());
                        ps.setString(4, i.inspectionStatus().name());
                        ps.setInt(5, i.inspectedQuantity());
                        ps.setInt(6, i.acceptedQuantity());
                        ps.setInt(7, i.reworkQuantity());
                        ps.setInt(8, i.rejectedQuantity());
                        ps.setString(9, i.notes());
                        ps.setTimestamp(10, JdbcHelper.toTimestamp(inspectedAt));
                        ps.setTimestamp(11, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(12, JdbcHelper.toTimestamp(updated));
                    });
            return new Inspection(id, i.batchId(), i.inspectorId(), i.inspectionType(), i.inspectionStatus(),
                    i.inspectedQuantity(), i.acceptedQuantity(), i.reworkQuantity(), i.rejectedQuantity(),
                    i.notes(), inspectedAt, created, updated);
        }
        LocalDateTime updated = i.updatedAt() != null ? i.updatedAt() : now;
        jdbc.update(
                """
                UPDATE inspections SET batch_id = ?, inspector_id = ?, inspection_type = ?, inspection_status = ?,
                inspected_quantity = ?, accepted_quantity = ?, rework_quantity = ?, rejected_quantity = ?,
                notes = ?, inspected_at = ?, updated_at = ? WHERE id = ?
                """,
                ps -> {
                    ps.setInt(1, i.batchId());
                    ps.setInt(2, i.inspectorId());
                    ps.setString(3, i.inspectionType().name());
                    ps.setString(4, i.inspectionStatus().name());
                    ps.setInt(5, i.inspectedQuantity());
                    ps.setInt(6, i.acceptedQuantity());
                    ps.setInt(7, i.reworkQuantity());
                    ps.setInt(8, i.rejectedQuantity());
                    ps.setString(9, i.notes());
                    ps.setTimestamp(10, JdbcHelper.toTimestamp(i.inspectedAt()));
                    ps.setTimestamp(11, JdbcHelper.toTimestamp(updated));
                    ps.setInt(12, i.id());
                });
        return new Inspection(i.id(), i.batchId(), i.inspectorId(), i.inspectionType(), i.inspectionStatus(),
                i.inspectedQuantity(), i.acceptedQuantity(), i.reworkQuantity(), i.rejectedQuantity(),
                i.notes(), i.inspectedAt(), i.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM inspections WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    static void appendFilterClauses(StringBuilder sql, List<Object> params, InspectionFilter filter) {
        if (filter == null) {
            return;
        }
        if (filter.fromDate() != null) {
            sql.append(" AND i.inspected_at >= ?");
            params.add(filter.fromDate().atStartOfDay());
        }
        if (filter.toDate() != null) {
            sql.append(" AND i.inspected_at < ?");
            params.add(filter.toDate().plusDays(1).atStartOfDay());
        }
        if (filter.productId() != null) {
            sql.append(" AND o.product_id = ?");
            params.add(filter.productId());
        }
        if (filter.batchId() != null) {
            sql.append(" AND i.batch_id = ?");
            params.add(filter.batchId());
        }
    }

    static void bindParams(java.sql.PreparedStatement ps, List<Object> params) throws SQLException {
        for (int idx = 0; idx < params.size(); idx++) {
            Object val = params.get(idx);
            if (val instanceof LocalDateTime ldt) {
                ps.setTimestamp(idx + 1, JdbcHelper.toTimestamp(ldt));
            } else {
                ps.setInt(idx + 1, (Integer) val);
            }
        }
    }

    private Inspection mapRow(ResultSet rs) throws SQLException {
        return new Inspection(
                rs.getInt("id"),
                rs.getInt("batch_id"),
                rs.getInt("inspector_id"),
                InspectionType.valueOf(rs.getString("inspection_type")),
                InspectionStatus.valueOf(rs.getString("inspection_status")),
                rs.getInt("inspected_quantity"),
                rs.getInt("accepted_quantity"),
                rs.getInt("rework_quantity"),
                rs.getInt("rejected_quantity"),
                rs.getString("notes"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("inspected_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
