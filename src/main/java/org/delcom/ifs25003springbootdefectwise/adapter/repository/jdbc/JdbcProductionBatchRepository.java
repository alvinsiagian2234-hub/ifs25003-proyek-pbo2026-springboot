package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcProductionBatchRepository implements ProductionBatchRepository {

    private final JdbcHelper jdbc;

    public JdbcProductionBatchRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ProductionBatch> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM production_batches WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public Optional<ProductionBatch> findByBatchCode(String batchCode) {
        return jdbc.queryOne("SELECT * FROM production_batches WHERE UPPER(batch_code) = UPPER(?)",
                ps -> ps.setString(1, batchCode), this::mapRow);
    }

    @Override
    public List<ProductionBatch> findByProductionOrderId(Integer productionOrderId) {
        return jdbc.queryList("SELECT * FROM production_batches WHERE production_order_id = ? ORDER BY id DESC",
                ps -> ps.setInt(1, productionOrderId), this::mapRow);
    }

    @Override
    public long countByProductionOrderId(Integer productionOrderId) {
        return jdbc.queryOne("SELECT COUNT(*) FROM production_batches WHERE production_order_id = ?",
                ps -> ps.setInt(1, productionOrderId), rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public List<ProductionBatch> findAll() {
        return jdbc.queryList("SELECT * FROM production_batches ORDER BY id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public ProductionBatch save(ProductionBatch b) {
        LocalDateTime now = LocalDateTime.now();
        if (b.id() == null) {
            LocalDateTime created = b.createdAt() != null ? b.createdAt() : now;
            LocalDateTime updated = b.updatedAt() != null ? b.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO production_batches (batch_code, production_order_id, target_quantity, produced_quantity,
                        status, started_at, completed_at, notes, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setString(1, b.batchCode());
                        ps.setInt(2, b.productionOrderId());
                        ps.setInt(3, b.targetQuantity());
                        ps.setInt(4, b.producedQuantity());
                        ps.setString(5, b.status().name());
                        ps.setTimestamp(6, JdbcHelper.toTimestamp(b.startedAt()));
                        ps.setTimestamp(7, JdbcHelper.toTimestamp(b.completedAt()));
                        ps.setString(8, b.notes());
                        ps.setTimestamp(9, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(10, JdbcHelper.toTimestamp(updated));
                    });
            return new ProductionBatch(id, b.batchCode(), b.productionOrderId(), b.targetQuantity(), b.producedQuantity(),
                    b.status(), b.startedAt(), b.completedAt(), b.notes(), created, updated);
        }
        LocalDateTime updated = b.updatedAt() != null ? b.updatedAt() : now;
        jdbc.update(
                """
                UPDATE production_batches SET batch_code = ?, production_order_id = ?, target_quantity = ?,
                produced_quantity = ?, status = ?, started_at = ?, completed_at = ?, notes = ?, updated_at = ?
                WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, b.batchCode());
                    ps.setInt(2, b.productionOrderId());
                    ps.setInt(3, b.targetQuantity());
                    ps.setInt(4, b.producedQuantity());
                    ps.setString(5, b.status().name());
                    ps.setTimestamp(6, JdbcHelper.toTimestamp(b.startedAt()));
                    ps.setTimestamp(7, JdbcHelper.toTimestamp(b.completedAt()));
                    ps.setString(8, b.notes());
                    ps.setTimestamp(9, JdbcHelper.toTimestamp(updated));
                    ps.setInt(10, b.id());
                });
        return new ProductionBatch(b.id(), b.batchCode(), b.productionOrderId(), b.targetQuantity(), b.producedQuantity(),
                b.status(), b.startedAt(), b.completedAt(), b.notes(), b.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM production_batches WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private ProductionBatch mapRow(ResultSet rs) throws SQLException {
        return new ProductionBatch(
                rs.getInt("id"),
                rs.getString("batch_code"),
                rs.getInt("production_order_id"),
                rs.getInt("target_quantity"),
                rs.getInt("produced_quantity"),
                ProductionBatchStatus.valueOf(rs.getString("status")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("started_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("completed_at")),
                rs.getString("notes"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
