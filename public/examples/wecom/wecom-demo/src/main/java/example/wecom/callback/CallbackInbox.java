package example.wecom.callback;

import java.sql.DriverManager;
import java.sql.SQLException;

public final class CallbackInbox {
    private final String jdbcUrl;
    public CallbackInbox(String jdbcUrl) throws SQLException {
        this.jdbcUrl = jdbcUrl;
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS callback_inbox ("
                    + "event_key VARCHAR(64) PRIMARY KEY, payload CLOB NOT NULL, "
                    + "status VARCHAR(16) DEFAULT 'pending' NOT NULL, "
                    + "received_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL)");
        }
    }

    public boolean accept(String key, String payload) throws SQLException {
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.prepareStatement("INSERT INTO callback_inbox(event_key, payload) VALUES (?, ?)")) {
            statement.setString(1, key);
            statement.setString(2, payload);
            statement.executeUpdate(); // 自动提交成功后，HTTP 层才确认接收。
            return true;
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) return false;
            throw exception;
        }
    }

    public long pendingCount() throws SQLException {
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT COUNT(*) FROM callback_inbox WHERE status='pending'")) {
            result.next();
            return result.getLong(1);
        }
    }
}
