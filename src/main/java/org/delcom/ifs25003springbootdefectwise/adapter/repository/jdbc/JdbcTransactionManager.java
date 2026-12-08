package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.domain.port.TransactionManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

public class JdbcTransactionManager implements TransactionManager {

    private final DataSource dataSource;
    private final ThreadLocal<Connection> currentConnection = new ThreadLocal<>();

    public JdbcTransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public <T> T executeInTransaction(Supplier<T> action) {
        if (currentConnection.get() != null) {
            return action.get();
        }
        try (Connection conn = dataSource.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            currentConnection.set(conn);
            try {
                T result = action.get();
                conn.commit();
                return result;
            } catch (RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                currentConnection.remove();
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DomainException("Kesalahan transaksi database.", ex);
        }
    }

    <T> T withConnection(SqlFunction<Connection, T> callback) {
        Connection active = currentConnection.get();
        if (active != null) {
            return runChecked(active, callback);
        }
        try (Connection conn = dataSource.getConnection()) {
            return runChecked(conn, callback);
        } catch (SQLException ex) {
            throw new DomainException("Kesalahan koneksi database.", ex);
        }
    }

    private <T> T runChecked(Connection conn, SqlFunction<Connection, T> callback) {
        try {
            return callback.apply(conn);
        } catch (SQLException ex) {
            throw new DomainException("Kesalahan operasi database.", ex);
        }
    }

    @FunctionalInterface
    public interface SqlFunction<I, O> {
        O apply(I input) throws SQLException;
    }
}
