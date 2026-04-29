package ru.otus.java.basic.webdiploma.repository;

import ru.otus.java.basic.webdiploma.config.AppConfig;

import java.sql.*;
import java.time.LocalDateTime;

public class AuditRepository {
    private static final String DB_URL = AppConfig.getDbUrl();

    static {
        initDb();
    }

    private static void initDb() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            Statement stmt = conn.createStatement();
            stmt.execute("CREATE TABLE IF NOT EXISTS audit_logs (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "method VARCHAR(10), " +
                    "uri VARCHAR(255), " +
                    "status_code INT, " +
                    "duration_ms INT, " +
                    "ip_address VARCHAR(50), " +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void logRequest(String method, String uri, int statusCode, long durationMs, String ip) {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO audit_logs (method, uri, status_code, duration_ms, ip_address) VALUES (?, ?, ?, ?, ?)")) {
            stmt.setString(1, method);
            stmt.setString(2, uri);
            stmt.setInt(3, statusCode);
            stmt.setInt(4, (int) durationMs);
            stmt.setString(5, ip);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error writing audit log: " + e.getMessage());
        }
    }

    public java.util.List<AuditLog> findAll() {
        java.util.List<AuditLog> logs = new java.util.ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 100")) {
            while (rs.next()) {
                logs.add(new AuditLog(
                        rs.getLong("id"),
                        rs.getString("method"),
                        rs.getString("uri"),
                        rs.getInt("status_code"),
                        rs.getInt("duration_ms"),
                        rs.getString("ip_address"),
                        rs.getTimestamp("timestamp").toLocalDateTime()
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return logs;
    }

    public static class AuditLog {
        public Long id;
        public String method;
        public String uri;
        public int statusCode;
        public int durationMs;
        public String ip;
        public LocalDateTime timestamp;

        public AuditLog(Long id, String method, String uri, int statusCode, int durationMs, String ip, LocalDateTime timestamp) {
            this.id = id;
            this.method = method;
            this.uri = uri;
            this.statusCode = statusCode;
            this.durationMs = durationMs;
            this.ip = ip;
            this.timestamp = timestamp;
        }
    }
}
