package com.smartcar.database;

import com.smartcar.exception.DatabaseException;
import com.smartcar.logging.AppLogger;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages MySQL JDBC connections using external configuration in config/db.properties.
 * Keeps database credentials outside Java source code and reports connection diagnostics.
 */
public class DBConnection {
    private static final String CONFIG_PATH = "config/db.properties";

    private static String driverClass = "com.mysql.cj.jdbc.Driver";
    private static String url = "jdbc:mysql://localhost:3306/smart_car_safety";
    private static String user = "root";
    private static String password = "";
    private static boolean configLoaded = false;
    private static String lastStatusMessage = "Not tested yet";

    private DBConnection() {}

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
            AppLogger.info("Database configuration loaded from " + path);
        } catch (IOException e) {
            configLoaded = false;
            lastStatusMessage = "Config file missing or unreadable (" + path + "): " + e.getMessage();
            AppLogger.warn(lastStatusMessage);
        }
    }

    /**
     * Opens and returns a JDBC Connection.
     */
    public static Connection getConnection() throws DatabaseException {
        if (!configLoaded) {
            loadConfig();
        }
        try {
            Class.forName(driverClass);
            Connection conn = DriverManager.getConnection(url, user, password);
            lastStatusMessage = "Connected to MySQL (" + url + ")";
            return conn;
        } catch (ClassNotFoundException e) {
            lastStatusMessage = "MySQL JDBC Driver JAR not found in classpath (" + driverClass + "). Running in offline memory mode.";
            AppLogger.warn(lastStatusMessage);
            throw new DatabaseException(lastStatusMessage, e);
        } catch (SQLException e) {
            lastStatusMessage = "MySQL connection failed: " + e.getMessage();
            AppLogger.error(lastStatusMessage);
            throw new DatabaseException(lastStatusMessage, e);
        }
    }

    /**
     * Tests connectivity without throwing exceptions to the caller.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (DatabaseException | SQLException e) {
            return false;
        }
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

    /**
     * Allows overriding DB URL in tests to simulate database failure cleanly.
     */
    public static synchronized void overrideUrlForTest(String testUrl) {
        url = testUrl;
        configLoaded = true;
    }
}
