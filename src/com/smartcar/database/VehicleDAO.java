package com.smartcar.database;

import com.smartcar.exception.DatabaseException;
import com.smartcar.logging.AppLogger;
import com.smartcar.model.Car;
import com.smartcar.model.Tyre;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * DAO for persisting car_details, driver_details, vehicle_logs, and tyre_pressure_logs.
 */
public class VehicleDAO {

    /**
     * Registers or updates car_details and driver_details together inside a JDBC transaction.
     */
    public boolean saveCarAndDriverTransaction(Car car) throws DatabaseException {
        String upsertCarSql = "INSERT INTO car_details (vin, model_name, total_distance_km, speed_limit_kmh, fuel_percentage) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE model_name = VALUES(model_name), "
                + "total_distance_km = VALUES(total_distance_km), "
                + "speed_limit_kmh = VALUES(speed_limit_kmh), "
                + "fuel_percentage = VALUES(fuel_percentage)";

        String insertDriverSql = "INSERT INTO driver_details (car_vin, driver_name, emergency_contact_name, emergency_contact_phone) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement carStmt = conn.prepareStatement(upsertCarSql);
                 PreparedStatement driverStmt = conn.prepareStatement(insertDriverSql)) {

                carStmt.setString(1, car.getVin());
                carStmt.setString(2, car.getModelName());
                carStmt.setDouble(3, car.getTotalDistanceKm());
                carStmt.setDouble(4, car.getSpeedLimit());
                carStmt.setDouble(5, car.getFuelTank().getFuelPercentage());
                carStmt.executeUpdate();

                driverStmt.setString(1, car.getVin());
                driverStmt.setString(2, car.getDriverName());
                driverStmt.setString(3, car.getEmergencyContact().getName());
                driverStmt.setString(4, car.getEmergencyContact().getPhoneNumber());
                driverStmt.executeUpdate();

                conn.commit();
                AppLogger.info("Transaction committed: car_details and driver_details updated.");
                return true;
            } catch (SQLException e) {
                conn.rollback();
                AppLogger.error("Transaction rolled back in saveCarAndDriverTransaction: " + e.getMessage());
                throw new DatabaseException("Failed to save car and driver details.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Database error during car/driver transaction.", e);
        }
    }

    /**
     * Logs a periodic background telemetry snapshot into vehicle_logs.
     */
    public void saveVehicleLog(Car car) {
        String sql = "INSERT INTO vehicle_logs (car_vin, engine_status, speed_kmh, fuel_percentage, gear_mode) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, car.getVin());
            ps.setString(2, car.getEngine().getStatus().name());
            ps.setDouble(3, car.getCurrentSpeed());
            ps.setDouble(4, car.getFuelTank().getFuelPercentage());
            ps.setString(5, car.getCurrentGear().name());
            ps.executeUpdate();
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("Skipped vehicle_logs DB write (offline/error): " + e.getMessage());
        }
    }

    /**
     * Logs a tyre pressure reading into tyre_pressure_logs.
     */
    public void saveTyrePressureLog(String vin, Tyre tyre) {
        String sql = "INSERT INTO tyre_pressure_logs (car_vin, tyre_position, pressure_psi, tyre_status) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            ps.setString(2, tyre.getPosition());
            ps.setDouble(3, tyre.getCurrentPressurePsi());
            ps.setString(4, tyre.getTyreStatus().name());
            ps.executeUpdate();
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("Skipped tyre_pressure_logs DB write: " + e.getMessage());
        }
    }

    /**
     * Reads summary row count from car_details for diagnostics.
     */
    public String getCarDatabaseSummary(String vin) {
        String sql = "SELECT model_name, total_distance_km, speed_limit_kmh, fuel_percentage FROM car_details WHERE vin = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return String.format("Model: %s | Odometer: %.1f km | Limit: %.0f km/h | Fuel: %.1f%%",
                            rs.getString("model_name"),
                            rs.getDouble("total_distance_km"),
                            rs.getDouble("speed_limit_kmh"),
                            rs.getDouble("fuel_percentage"));
                }
                return "No record found in car_details for VIN " + vin;
            }
        } catch (DatabaseException | SQLException e) {
            return "Unavailable (" + e.getMessage() + ")";
        }
    }
}
