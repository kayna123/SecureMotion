package com.smartcar.database;

import com.smartcar.util.AppLogger;
import com.smartcar.util.DatabaseException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Simplified JDBC helper managing MySQL connections, lambda-based queries/updates,
 * and transactions. Reads credentials from config/db.properties and avoids log spam
 * when MySQL is offline.
 */
public class DBConnection {
    private static final String CONFIG_PATH = "config/db.properties";

    private static String driverClass = "com.mysql.cj.jdbc.Driver";
    private static String url = "jdbc:mysql://localhost:3306/smart_car_safety1";
    private static String user = "root";
    private static String password = "dbms";
    private static boolean configLoaded = false;
    private static volatile boolean offlineMode = false;
    private static volatile boolean offlineLogged = false;
    private static String lastStatusMessage = "Not tested yet";
    private static volatile boolean driverLoaded = false;
    private static URLClassLoader driverClassLoader;

    private static final class DriverShim implements Driver {
        private final Driver delegate;

        DriverShim(Driver delegate) {
            this.delegate = delegate;
        }

        @Override public Connection connect(String u, Properties info) throws SQLException { return delegate.connect(u, info); }
        @Override public boolean acceptsURL(String u) throws SQLException { return delegate.acceptsURL(u); }
        @Override public DriverPropertyInfo[] getPropertyInfo(String u, Properties info) throws SQLException { return delegate.getPropertyInfo(u, info); }
        @Override public int getMajorVersion() { return delegate.getMajorVersion(); }
        @Override public int getMinorVersion() { return delegate.getMinorVersion(); }
        @Override public boolean jdbcCompliant() { return delegate.jdbcCompliant(); }
        @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException { return delegate.getParentLogger(); }
    }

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
        String resolvedPath = new File(CONFIG_PATH).exists()
                ? CONFIG_PATH
                : (new File("SecureMotion/" + CONFIG_PATH).exists() ? "SecureMotion/" + CONFIG_PATH : CONFIG_PATH);
        loadConfig(resolvedPath);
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

    private static synchronized void ensureDriverLoaded() throws ClassNotFoundException, SQLException {
        if (driverLoaded) {
            return;
        }
        try {
            Class.forName(driverClass);
            driverLoaded = true;
            return;
        } catch (ClassNotFoundException originalError) {
            File libDir = new File("lib").isDirectory() ? new File("lib") : new File("SecureMotion/lib");
            File[] jars = libDir.isDirectory() ? libDir.listFiles((dir, name) -> name.endsWith(".jar")) : null;
            if (jars == null || jars.length == 0) {
                throw originalError;
            }
            try {
                URL[] urls = new URL[jars.length];
                for (int i = 0; i < jars.length; i++) {
                    urls[i] = jars[i].toURI().toURL();
                }
                driverClassLoader = new URLClassLoader(urls, DBConnection.class.getClassLoader());
                Class<?> clazz = Class.forName(driverClass, true, driverClassLoader);
                Driver driver = (Driver) clazz.getDeclaredConstructor().newInstance();
                DriverManager.registerDriver(new DriverShim(driver));
                driverLoaded = true;
            } catch (ReflectiveOperationException | IOException loadErr) {
                throw originalError;
            }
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
            ensureDriverLoaded();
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
