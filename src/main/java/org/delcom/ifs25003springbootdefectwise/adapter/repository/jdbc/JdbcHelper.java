package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcHelper {

    private final JdbcTransactionManager txManager;

    public JdbcHelper(JdbcTransactionManager txManager) {
        this.txManager = txManager;
    }

    public <T> Optional<T> queryOne(String sql, StatementBinder binder, RowMapper<T> mapper) {
        return txManager.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapper.map(rs)) : Optional.empty();
                }
            }
        });
    }

    public <T> List<T> queryList(String sql, StatementBinder binder, RowMapper<T> mapper) {
        return txManager.withConnection(conn -> {
            List<T> results = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        results.add(mapper.map(rs));
                    }
                }
            }
            return results;
        });
    }

    public Integer insertAndReturnId(String sql, StatementBinder binder) {
        return txManager.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                binder.bind(ps);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                    throw new DomainException("Database tidak mengembalikan ID yang dibuat.");
                }
            }
        });
    }

    public int update(String sql, StatementBinder binder) {
        return txManager.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                return ps.executeUpdate();
            }
        });
    }

    public void executeScript(String sqlScript) {
        txManager.withConnection(conn -> {
            try (Statement st = conn.createStatement()) {
                for (String raw : sqlScript.split(";")) {
                    String stmt = raw.trim();
                    if (!stmt.isEmpty()) {
                        st.execute(stmt);
                    }
                }
            }
            return null;
        });
    }

    public static Timestamp toTimestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    public static LocalDateTime toLocalDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    public static Date toDate(LocalDate value) {
        return value == null ? null : Date.valueOf(value);
    }

    public static LocalDate toLocalDate(Date value) {
        return value == null ? null : value.toLocalDate();
    }

    public static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    public static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
    }

    @FunctionalInterface
    public interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }
}
