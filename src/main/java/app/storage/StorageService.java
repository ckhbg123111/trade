package main.java.app.storage;

import main.java.app.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.util.logging.Logger;

public class StorageService {
    private static final Logger log = Logger.getLogger(StorageService.class.getName());

    private final String jdbcUrl;

    public StorageService(AppConfig config) {
        this.jdbcUrl = config.getStorage() != null ? config.getStorage().getUrl() : "jdbc:h2:file:./data/trade;MODE=MySQL";
    }

    public void init() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.createStatement().executeUpdate(
                    "CREATE TABLE IF NOT EXISTS trade_order (" +
                            "id IDENTITY PRIMARY KEY, " +
                            "ts BIGINT NOT NULL, " +
                            "mode VARCHAR(16), " +
                            "symbol VARCHAR(32), " +
                            "side VARCHAR(8), " +
                            "qty DOUBLE, " +
                            "price DOUBLE, " +
                            "status VARCHAR(32), " +
                            "clientOrderId VARCHAR(64), " +
                            "exchangeOrderId VARCHAR(64), " +
                            "message VARCHAR(2048)" +
                            ")");
            conn.createStatement().executeUpdate(
                    "CREATE TABLE IF NOT EXISTS position_event (" +
                            "id IDENTITY PRIMARY KEY, " +
                            "ts BIGINT NOT NULL, " +
                            "symbol VARCHAR(32), " +
                            "event VARCHAR(16), " +
                            "side VARCHAR(8), " +
                            "qty DOUBLE, " +
                            "price DOUBLE, " +
                            "reason VARCHAR(32)" +
                            ")");
            conn.createStatement().executeUpdate(
                    "CREATE TABLE IF NOT EXISTS metric (" +
                            "id IDENTITY PRIMARY KEY, " +
                            "ts BIGINT NOT NULL, " +
                            "name VARCHAR(64), " +
                            "value DOUBLE" +
                            ")");
            log.info("Storage schema ready");
        } catch (SQLException e) {
            throw new RuntimeException("Storage init error: " + e.getMessage(), e);
        }
    }

    public void recordOrder(String mode, String symbol, String side, double qty, Double price,
                            String status, String clientOrderId, String exchangeOrderId, String message) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO trade_order (ts, mode, symbol, side, qty, price, status, clientOrderId, exchangeOrderId, message) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
            );
            ps.setLong(1, Instant.now().toEpochMilli());
            ps.setString(2, mode);
            ps.setString(3, symbol);
            ps.setString(4, side);
            ps.setDouble(5, qty);
            if (price == null) ps.setNull(6, java.sql.Types.DOUBLE); else ps.setDouble(6, price);
            ps.setString(7, status);
            ps.setString(8, clientOrderId);
            ps.setString(9, exchangeOrderId);
            ps.setString(10, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.warning("recordOrder error: " + e.getMessage());
        }
    }

    public void recordPositionEvent(String symbol, String event, String side, double qty, Double price, String reason) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO position_event (ts, symbol, event, side, qty, price, reason) VALUES (?, ?, ?, ?, ?, ?, ?)"
            );
            ps.setLong(1, Instant.now().toEpochMilli());
            ps.setString(2, symbol);
            ps.setString(3, event);
            ps.setString(4, side);
            ps.setDouble(5, qty);
            if (price == null) ps.setNull(6, java.sql.Types.DOUBLE); else ps.setDouble(6, price);
            ps.setString(7, reason);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.warning("recordPositionEvent error: " + e.getMessage());
        }
    }

    public void recordMetric(String name, double value) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO metric (ts, name, value) VALUES (?, ?, ?)"
            );
            ps.setLong(1, Instant.now().toEpochMilli());
            ps.setString(2, name);
            ps.setDouble(3, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.warning("recordMetric error: " + e.getMessage());
        }
    }
}


