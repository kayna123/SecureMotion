package com.smartcar.database;

import com.smartcar.exception.DatabaseException;
import com.smartcar.logging.AppLogger;
import com.smartcar.model.MaintenanceRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for saving and reading maintenance_history records in MySQL.
 */
public class MaintenanceDAO {

    public boolean saveMaintenanceRecord(String vin, MaintenanceRecord record) {
        String sql = "INSERT INTO maintenance_history (car_vin, component_name, health_status, recommendation, odometer_km, service_date) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            ps.setString(2, record.getComponent());
            ps.setString(3, record.getStatus());
            ps.setString(4, record.getRecommendation());
            ps.setDouble(5, record.getOdometerKm());
            ps.setTimestamp(6, Timestamp.valueOf(record.getRecordDate()));
            ps.executeUpdate();
            return true;
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("MaintenanceDB save failed (offline fallback active): " + e.getMessage());
            return false;
        }
    }

    public List<MaintenanceRecord> getMaintenanceHistory(String vin) {
        List<MaintenanceRecord> list = new ArrayList<>();
        String sql = "SELECT component_name, health_status, recommendation, odometer_km, service_date "
                + "FROM maintenance_history WHERE car_vin = ? ORDER BY service_date DESC LIMIT 50";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new MaintenanceRecord(
                            rs.getString("component_name"),
                            rs.getString("health_status"),
                            rs.getString("recommendation"),
                            rs.getDouble("odometer_km"),
                            rs.getTimestamp("service_date").toLocalDateTime()
                    ));
                }
            }
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("Could not query maintenance_history from MySQL: " + e.getMessage());
        }
        return list;
    }
}
