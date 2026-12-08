package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcProductRepository implements ProductRepository {

    private static final Map<String, String> SORT_ALLOWLIST = Map.of(
            "sku", "sku",
            "name", "name",
            "product_type", "product_type",
            "created_at", "created_at"
    );

    private final JdbcHelper jdbc;

    public JdbcProductRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Product> findById(Integer id) {
        return jdbc.queryOne("SELECT * FROM products WHERE id = ?", ps -> ps.setInt(1, id), this::mapRow);
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        return jdbc.queryOne("SELECT * FROM products WHERE UPPER(sku) = UPPER(?)", ps -> ps.setString(1, sku), this::mapRow);
    }

    @Override
    public List<Product> findAll() {
        return jdbc.queryList("SELECT * FROM products ORDER BY id DESC", ps -> {}, this::mapRow);
    }

    @Override
    public List<Product> findAllActive() {
        return jdbc.queryList("SELECT * FROM products WHERE is_active = TRUE ORDER BY name ASC", ps -> {}, this::mapRow);
    }

    @Override
    public List<Product> search(String query, Boolean activeOnly, String sortBy, boolean ascending) {
        StringBuilder sql = new StringBuilder("SELECT * FROM products WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(sku) LIKE ? OR LOWER(name) LIKE ? OR LOWER(product_type) LIKE ?)");
            String pattern = "%" + query.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (activeOnly != null) {
            sql.append(" AND is_active = ?");
            params.add(activeOnly);
        }
        String sortCol = sortBy != null ? SORT_ALLOWLIST.getOrDefault(sortBy, "name") : "name";
        sql.append(" ORDER BY ").append(sortCol).append(ascending ? " ASC" : " DESC");

        return jdbc.queryList(sql.toString(), ps -> {
            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Boolean b) {
                    ps.setBoolean(i + 1, b);
                } else {
                    ps.setString(i + 1, val.toString());
                }
            }
        }, this::mapRow);
    }

    @Override
    public Product save(Product p) {
        LocalDateTime now = LocalDateTime.now();
        if (p.id() == null) {
            LocalDateTime created = p.createdAt() != null ? p.createdAt() : now;
            LocalDateTime updated = p.updatedAt() != null ? p.updatedAt() : created;
            Integer id = jdbc.insertAndReturnId(
                    """
                    INSERT INTO products (sku, name, product_type, description, is_active, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    ps -> {
                        ps.setString(1, p.sku());
                        ps.setString(2, p.name());
                        ps.setString(3, p.productType());
                        ps.setString(4, p.description());
                        ps.setBoolean(5, p.active());
                        ps.setTimestamp(6, JdbcHelper.toTimestamp(created));
                        ps.setTimestamp(7, JdbcHelper.toTimestamp(updated));
                    });
            return new Product(id, p.sku(), p.name(), p.productType(), p.description(), p.active(), created, updated);
        }
        LocalDateTime updated = p.updatedAt() != null ? p.updatedAt() : now;
        jdbc.update(
                """
                UPDATE products SET sku = ?, name = ?, product_type = ?, description = ?,
                is_active = ?, updated_at = ? WHERE id = ?
                """,
                ps -> {
                    ps.setString(1, p.sku());
                    ps.setString(2, p.name());
                    ps.setString(3, p.productType());
                    ps.setString(4, p.description());
                    ps.setBoolean(5, p.active());
                    ps.setTimestamp(6, JdbcHelper.toTimestamp(updated));
                    ps.setInt(7, p.id());
                });
        return new Product(p.id(), p.sku(), p.name(), p.productType(), p.description(), p.active(), p.createdAt(), updated);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM products WHERE id = ?", ps -> ps.setInt(1, id)) > 0;
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("sku"),
                rs.getString("name"),
                rs.getString("product_type"),
                rs.getString("description"),
                rs.getBoolean("is_active"),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")),
                JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }
}
