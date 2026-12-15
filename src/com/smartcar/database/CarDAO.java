package com.smartcar.database;

import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.MaintenanceRecord;
import com.smartcar.model.SafetyAlert;
import com.smartcar.model.TripRecord;
import com.smartcar.model.Tyre;
import com.smartcar.util.AppLogger;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

/**
 * Unified, simple Data Access Object (DAO) for all Smart Car tables.
 * Uses DBConnection lambda helpers to keep JDBC code short and readable.
 */
public class CarDAO {

    // --- Car & Driver (Transaction) ---

    public boolean saveCarAndDriverTransaction(Car car) {
        String upsertCarSql = "INSERT INTO car_details (vin, model_name, total_distance_km, speed_limit_kmh, fuel_percentage) "
                + "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE model_name = VALUES(model_name), "
                + "total_distance_km = VALUES(total_distance_km), speed_limit_kmh = VALUES(speed_limit_kmh), "
                + "fuel_percentage = VALUES(fuel_percentage)";
        String insertDriverSql = "INSERT INTO driver_details (car_vin, driver_name, emergency_contact_name, emergency_contact_phone) "
                + "VALUES (?, ?, ?, ?)";

        boolean committed = DBConnection.executeTransaction(conn -> {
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
            }
        });
        if (committed) {
            AppLogger.info("Transaction committed: car_details and driver_details updated.");
        }
        return committed;
    }

    public String getCarDatabaseSummary(String vin) {
        String sql = "SELECT model_name, total_distance_km, speed_limit_kmh, fuel_percentage FROM car_details WHERE vin = ?";
        List<String> rows = DBConnection.executeQuery(
                sql,
                ps -> ps.setString(1, vin),
                rs -> String.format("Model: %s | Odometer: %.1f km | Limit: %.0f km/h | Fuel: %.1f%%",
                        rs.getString("model_name"),
                        rs.getDouble("total_distance_km"),
                        rs.getDouble("speed_limit_kmh"),
                        rs.getDouble("fuel_percentage"))
        );
        return rows.isEmpty() ? "No record found (or MySQL offline)" : rows.get(0);
    }

    // --- Telemetry & Tyre Logs ---

    public void saveVehicleLog(Car car) {
        String sql = "INSERT INTO vehicle_logs (car_vin, engine_status, speed_kmh, fuel_percentage, gear_mode) VALUES (?, ?, ?, ?, ?)";
        DBConnection.executeUpdate(sql, ps -> {
            ps.setString(1, car.getVin());
            ps.setString(2, car.getEngine().getStatus().name());
            ps.setDouble(3, car.getCurrentSpeed());
            ps.setDouble(4, car.getFuelTank().getFuelPercentage());
            ps.setString(5, car.getCurrentGear().name());
        });
    }

    public void saveTyrePressureLog(String vin, Tyre tyre) {
        String sql = "INSERT INTO tyre_pressure_logs (car_vin, tyre_position, pressure_psi, tyre_status) VALUES (?, ?, ?, ?)";
        DBConnection.executeUpdate(sql, ps -> {
            ps.setString(1, vin);
            ps.setString(2, tyre.getPosition());
            ps.setDouble(3, tyre.getCurrentPressurePsi());
            ps.setString(4, tyre.getTyreStatus().name());
        });
    }

    // --- Trips & Fuel (Transaction) ---

    public boolean saveTripWithFuelTransaction(String vin, TripRecord trip, double updatedTotalDistance) {
        String insertTripSql = "INSERT INTO trip_history (car_vin, distance_km, fuel_consumed_litres, average_mileage, trip_date) VALUES (?, ?, ?, ?, ?)";
        String insertFuelSql = "INSERT INTO fuel_consumption (trip_id, car_vin, litres_consumed, mileage_km_per_litre) VALUES (?, ?, ?, ?)";
        String updateCarSql = "UPDATE car_details SET total_distance_km = ? WHERE vin = ?";

        boolean committed = DBConnection.executeTransaction(conn -> {
            try (PreparedStatement tripStmt = conn.prepareStatement(insertTripSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement fuelStmt = conn.prepareStatement(insertFuelSql);
                 PreparedStatement carStmt = conn.prepareStatement(updateCarSql)) {

                tripStmt.setString(1, vin);
                tripStmt.setDouble(2, trip.getDistanceKm());
                tripStmt.setDouble(3, trip.getFuelConsumedLitres());
                tripStmt.setDouble(4, trip.getAverageMileage());
                tripStmt.setTimestamp(5, Timestamp.valueOf(trip.getTripDate()));
                tripStmt.executeUpdate();

                int tripId = 0;
                try (ResultSet keys = tripStmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        tripId = keys.getInt(1);
                        trip.setTripId(tripId);
                    }
                }

                fuelStmt.setInt(1, tripId);
                fuelStmt.setString(2, vin);
                fuelStmt.setDouble(3, trip.getFuelConsumedLitres());
                fuelStmt.setDouble(4, trip.getAverageMileage());
                fuelStmt.executeUpdate();

                carStmt.setDouble(1, updatedTotalDistance);
                carStmt.setString(2, vin);
                carStmt.executeUpdate();
            }
        });
        if (committed) {
            AppLogger.info("Trip transaction committed (Trip ID: " + trip.getTripId() + ")");
        }
        return committed;
    }

    public List<TripRecord> getTripHistory(String vin) {
        String sql = "SELECT trip_id, distance_km, fuel_consumed_litres, average_mileage, trip_date "
                + "FROM trip_history WHERE car_vin = ? ORDER BY trip_date DESC LIMIT 50";
        return DBConnection.executeQuery(
                sql,
                ps -> ps.setString(1, vin),
                rs -> new TripRecord(
                        rs.getInt("trip_id"),
                        rs.getDouble("distance_km"),
                        rs.getDouble("fuel_consumed_litres"),
                        rs.getDouble("average_mileage"),
                        rs.getTimestamp("trip_date").toLocalDateTime())
        );
    }

    // --- Safety Alerts ---

    public boolean saveAlert(String vin, SafetyAlert alert) {
        String sql = "INSERT INTO safety_alerts (car_vin, alert_type, severity, message, vehicle_speed, alert_time) VALUES (?, ?, ?, ?, ?, ?)";
        return DBConnection.executeUpdate(sql, ps -> {
            ps.setString(1, vin);
            ps.setString(2, alert.getAlertType());
            ps.setString(3, alert.getSeverity().name());
            ps.setString(4, alert.getMessage());
            ps.setDouble(5, alert.getVehicleSpeed());
            ps.setTimestamp(6, Timestamp.valueOf(alert.getTimestamp()));
        });
    }

    public List<SafetyAlert> getAllAlerts(String vin) {
        String sql = "SELECT alert_type, severity, message, vehicle_speed, alert_time "
                + "FROM safety_alerts WHERE car_vin = ? ORDER BY alert_time DESC LIMIT 50";
        return DBConnection.executeQuery(
                sql,
                ps -> ps.setString(1, vin),
                rs -> new SafetyAlert(
                        rs.getString("alert_type"),
                        AlertSeverity.valueOf(rs.getString("severity")),
                        rs.getString("message"),
                        rs.getDouble("vehicle_speed"),
                        rs.getTimestamp("alert_time").toLocalDateTime())
        );
    }

    // --- Maintenance ---

    public boolean saveMaintenanceRecord(String vin, MaintenanceRecord record) {
        String sql = "INSERT INTO maintenance_history (car_vin, component_name, health_status, recommendation, odometer_km, service_date) VALUES (?, ?, ?, ?, ?, ?)";
        return DBConnection.executeUpdate(sql, ps -> {
            ps.setString(1, vin);
            ps.setString(2, record.getComponent());
            ps.setString(3, record.getStatus());
            ps.setString(4, record.getRecommendation());
            ps.setDouble(5, record.getOdometerKm());
            ps.setTimestamp(6, Timestamp.valueOf(record.getRecordDate()));
        });
    }

    public List<MaintenanceRecord> getMaintenanceHistory(String vin) {
        String sql = "SELECT component_name, health_status, recommendation, odometer_km, service_date "
                + "FROM maintenance_history WHERE car_vin = ? ORDER BY service_date DESC LIMIT 50";
        return DBConnection.executeQuery(
                sql,
                ps -> ps.setString(1, vin),
                rs -> new MaintenanceRecord(
                        rs.getString("component_name"),
                        rs.getString("health_status"),
                        rs.getString("recommendation"),
                        rs.getDouble("odometer_km"),
                        rs.getTimestamp("service_date").toLocalDateTime())
        );
    }
}
