package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcProductionOrderRepository implements ProductionOrderRepository {

    private final JdbcHelper jdbc;

    public JdbcProductionOrderRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ProductionOrder> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM production_orders WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public Optional<ProductionOrder> findByOrderNumber(String orderNumber) {
        return jdbc.queryOne("SELECT * FROM production_orders WHERE UPPER(order_number) = UPPER(?)",
                ps -> ps.setString(1, orderNumber), this::mapRow);
    }

    @Override
    public List<ProductionOrder> findByProductId(Integer productId) {
        return jdbc.queryList("SELECT * FROM production_orders WHERE product_id = ? ORDER BY id DESC",
                ps -> ps.setInt(1, productId), this::mapRow);
    }

    @Override
    public long countByProductId(Integer productId) {
        return jdbc.queryOne("SELECT COUNT(*) FROM production_orders WHERE product_id = ?",
                ps -> ps.setInt(1, productId), rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public List<ProductionOrder> findAll() {
        return jdbc.queryList("SELECT * FROM production_orders ORDER BY id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public ProductionOrder save(ProductionOrder o) {
        LocalDateTime now = LocalDateTime.now();
        if (o.id() == null) {
            LocalDateTime created = o.createdAt() != null ? o.createdAt() : now;
            LocalDateTime updated = o.updatedAt() != null ? o.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO production_orders (order_number, product_id, customer_reference, planned_quantity,
                        due_date, status, notes, created_by, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setString(1, o.orderNumber());
                        ps.setInt(2, o.productId());
                        ps.setString(3, o.customerReference());
                        ps.setInt(4, o.plannedQuantity());
                        ps.setDate(5, JdbcHelper.toDate(o.dueDate()));
                        ps.setString(6, o.status().name());
                        ps.setString(7, o.notes());
                        ps.setInt(8, o.createdBy());
                        ps.setTimestamp(9, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(10, JdbcHelper.toTimestamp(updated));
                    });
            return new ProductionOrder(id, o.orderNumber(), o.productId(), o.customerReference(), o.plannedQuantity(),
                    o.dueDate(), o.status(), o.notes(), o.createdBy(), created, updated);
        }
        LocalDateTime updated = o.updatedAt() != null ? o.updatedAt() : now;
        jdbc.update(
                """
                UPDATE production_orders SET order_number = ?, product_id = ?, customer_reference = ?,
                planned_quantity = ?, due_date = ?, status = ?, notes = ?, updated_at = ? WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, o.orderNumber());
                    ps.setInt(2, o.productId());
                    ps.setString(3, o.customerReference());
                    ps.setInt(4, o.plannedQuantity());
                    ps.setDate(5, JdbcHelper.toDate(o.dueDate()));
                    ps.setString(6, o.status().name());
                    ps.setString(7, o.notes());
                    ps.setTimestamp(8, JdbcHelper.toTimestamp(updated));
                    ps.setInt(9, o.id());
                });
        return new ProductionOrder(o.id(), o.orderNumber(), o.productId(), o.customerReference(), o.plannedQuantity(),
                o.dueDate(), o.status(), o.notes(), o.createdBy(), o.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM production_orders WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private ProductionOrder mapRow(ResultSet rs) throws SQLException {
        return new ProductionOrder(
                rs.getInt("id"),
                rs.getString("order_number"),
                rs.getInt("product_id"),
                rs.getString("customer_reference"),
                rs.getInt("planned_quantity"),
                JdbcHelper.toLocalDate(rs.getDate("due_date")),
                ProductionOrderStatus.valueOf(rs.getString("status")),
                rs.getString("notes"),
                rs.getInt("created_by"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
