package com.smartcar.database;

import com.smartcar.exception.DatabaseException;
import com.smartcar.logging.AppLogger;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.SafetyAlert;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for saving and querying safety alerts in the MySQL safety_alerts table.
 */
public class SafetyAlertDAO {

    /**
     * Saves a safety alert into safety_alerts. Returns true if saved to MySQL.
     */
    public boolean saveAlert(String vin, SafetyAlert alert) {
        String sql = "INSERT INTO safety_alerts (car_vin, alert_type, severity, message, vehicle_speed, alert_time) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            ps.setString(2, alert.getAlertType());
            ps.setString(3, alert.getSeverity().name());
            ps.setString(4, alert.getMessage());
            ps.setDouble(5, alert.getVehicleSpeed());
            ps.setTimestamp(6, Timestamp.valueOf(alert.getTimestamp()));
            ps.executeUpdate();
            return true;
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("SafetyAlertDB save failed (offline fallback active): " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves recent safety alerts from MySQL. Returns empty list if DB is unavailable.
     */
    public List<SafetyAlert> getAllAlerts(String vin) {
        List<SafetyAlert> alerts = new ArrayList<>();
        String sql = "SELECT alert_type, severity, message, vehicle_speed, alert_time "
                + "FROM safety_alerts WHERE car_vin = ? ORDER BY alert_time DESC LIMIT 50";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString("alert_type");
                    AlertSeverity severity = AlertSeverity.valueOf(rs.getString("severity"));
                    String message = rs.getString("message");
                    double speed = rs.getDouble("vehicle_speed");
                    Timestamp ts = rs.getTimestamp("alert_time");
                    alerts.add(new SafetyAlert(type, severity, message, speed, ts.toLocalDateTime()));
                }
            }
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("Could not query safety_alerts from MySQL: " + e.getMessage());
        }
        return alerts;
    }
}
