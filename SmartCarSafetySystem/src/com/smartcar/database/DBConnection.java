package com.smartcar.database;

import com.smartcar.util.AppLogger;
import com.smartcar.util.DatabaseException;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Simplified JDBC helper managing MySQL connections, lambda-based queries/updates,
 * and transactions. Reads credentials from config/db.properties and avoids log spam
 * when MySQL is offline.
 */
public class DBConnection {
    private static final String CONFIG_PATH = "config/db.properties";

    private static String driverClass = "com.mysql.cj.jdbc.Driver";
    private static String url = "jdbc:mysql://localhost:3306/smart_car_safety";
    private static String user = "root";
    private static String password = "";
    private static boolean configLoaded = false;
    private static volatile boolean offlineMode = false;
    private static volatile boolean offlineLogged = false;
    private static String lastStatusMessage = "Not tested yet";

    private DBConnection() {}

    // Functional interfaces for clean JDBC lambda expressions
    @FunctionalInterface
    public interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    @FunctionalInterface
    public interface TransactionWork {
        void execute(Connection conn) throws SQLException;
    }

    public static synchronized void loadConfig() {
        loadConfig(CONFIG_PATH);
    }

    public static synchronized void loadConfig(String path) {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(path)) {
            props.load(fis);
            driverClass = props.getProperty("db.driver", driverClass).trim();
            url = props.getProperty("db.url", url).trim();
            user = props.getProperty("db.user", user).trim();
            password = props.getProperty("db.password", "").trim();
            configLoaded = true;
            offlineMode = false;
            offlineLogged = false;
            AppLogger.info("Database configuration loaded from " + path);
        } catch (IOException e) {
            configLoaded = false;
            lastStatusMessage = "Config file missing (" + path + "): " + e.getMessage();
            AppLogger.warn(lastStatusMessage);
        }
    }

    /**
     * Opens a JDBC Connection and updates offline/online status cleanly.
     */
    public static Connection getConnection() throws DatabaseException {
        if (!configLoaded) {
            loadConfig();
        }
        try {
            Class.forName(driverClass);
            Connection conn = DriverManager.getConnection(url, user, password);
            offlineMode = false;
            offlineLogged = false;
            lastStatusMessage = "Connected to MySQL (" + url + ")";
            return conn;
        } catch (ClassNotFoundException e) {
            markOffline("MySQL JDBC Driver JAR not found (" + driverClass + "). Running in offline mode.");
            throw new DatabaseException(lastStatusMessage, e);
        } catch (SQLException e) {
            String firstLine = e.getMessage() == null ? "Unknown SQL error" : e.getMessage().split("\\R")[0];
            markOffline("MySQL offline/unreachable: " + firstLine);
            throw new DatabaseException(lastStatusMessage, e);
        }
    }

    private static synchronized void markOffline(String reason) {
        offlineMode = true;
        lastStatusMessage = reason;
        if (!offlineLogged) {
            offlineLogged = true;
            AppLogger.warn(reason + " (further offline warnings suppressed)");
        }
    }

    /**
     * Executes an INSERT, UPDATE, or DELETE using a lambda parameter binder.
     */
    public static boolean executeUpdate(String sql, StatementBinder binder) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            ps.executeUpdate();
            return true;
        } catch (DatabaseException | SQLException e) {
            return false;
        }
    }

    /**
     * Executes a SELECT query using lambdas for parameter binding and row mapping.
     */
    public static <T> List<T> executeQuery(String sql, StatementBinder binder, RowMapper<T> mapper) {
        List<T> results = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapper.map(rs));
                }
            }
        } catch (DatabaseException | SQLException ignored) {
            // Offline fallback returns empty list cleanly
        }
        return results;
    }

    /**
     * Runs multiple SQL operations inside a single atomic JDBC transaction (commit / rollback).
     */
    public static boolean executeTransaction(TransactionWork work) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                work.execute(conn);
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                AppLogger.error("JDBC transaction rolled back: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (DatabaseException | SQLException e) {
            return false;
        }
    }

    public static boolean testConnection() {
        offlineLogged = false; // Allow fresh status check
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (DatabaseException | SQLException e) {
            return false;
        }
    }

    public static boolean isOfflineMode() {
        return offlineMode;
    }

    public static String getUrl() {
        return url;
    }

    public static String getUser() {
        return user;
    }

    public static String getLastStatusMessage() {
        return lastStatusMessage;
    }

    public static synchronized void overrideUrlForTest(String testUrl) {
        url = testUrl;
        configLoaded = true;
        offlineMode = false;
        offlineLogged = false;
    }
}
