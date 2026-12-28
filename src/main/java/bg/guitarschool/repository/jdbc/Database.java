package bg.guitarschool.repository.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Общият JDBC код на хранилищата: връзка, параметри и обхождане на резултата. */
public class Database {
    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Превръща един ред от резултата в обект. */
    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection connection = connect();
             PreparedStatement statement = prepare(connection, sql, params);
             ResultSet rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) {
                result.add(mapper.map(rows));
            }
            return result;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        return query(sql, mapper, params).stream().findFirst();
    }

    /** За INSERT ... RETURNING id. */
    int insert(String sql, Object... params) {
        return query(sql, row -> row.getInt("id"), params).get(0);
    }

    public void ensureStudentAuthSchema() {
        update("ALTER TABLE student ADD COLUMN IF NOT EXISTS username VARCHAR(50)");
        update("ALTER TABLE student ADD COLUMN IF NOT EXISTS password_hash VARCHAR(64)");
        update("CREATE UNIQUE INDEX IF NOT EXISTS uq_student_username "
                + "ON student (LOWER(username)) WHERE username IS NOT NULL");
    }

    public void update(String sql, Object... params) {
        try (Connection connection = connect();
             PreparedStatement statement = prepare(connection, sql, params)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    public void updateBatch(String sql, List<Object[]> parameters) {
        if (parameters.isEmpty()) {
            return;
        }
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (Object[] row : parameters) {
                    for (int i = 0; i < row.length; i++) {
                        statement.setObject(i + 1, row[i]);
                    }
                    statement.addBatch();
                }
                int[] results = statement.executeBatch();
                for (int result : results) {
                    if (result == Statement.EXECUTE_FAILED || result == 0) {
                        throw new SQLException("Промяната не обнови записване.");
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
        return statement;
    }

    private static IllegalStateException failure(SQLException e) {
        return new IllegalStateException("Грешка в базата данни: " + e.getMessage(), e);
    }
}
