package com.smartcar.database;

import com.smartcar.exception.DatabaseException;
import com.smartcar.logging.AppLogger;
import com.smartcar.model.TripRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for trip_history and fuel_consumption tables using JDBC Transactions.
 */
public class TripDAO {

    /**
     * Atomically inserts into trip_history, fuel_consumption, and updates car_details odometer.
     * Uses JDBC transaction management (commit / rollback).
     */
    public boolean saveTripWithFuelTransaction(String vin, TripRecord trip, double updatedTotalDistance) {
        String insertTripSql = "INSERT INTO trip_history (car_vin, distance_km, fuel_consumed_litres, average_mileage, trip_date) "
                + "VALUES (?, ?, ?, ?, ?)";
        String insertFuelSql = "INSERT INTO fuel_consumption (trip_id, car_vin, litres_consumed, mileage_km_per_litre) "
                + "VALUES (?, ?, ?, ?)";
        String updateCarSql = "UPDATE car_details SET total_distance_km = ? WHERE vin = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement tripStmt = conn.prepareStatement(insertTripSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement fuelStmt = conn.prepareStatement(insertFuelSql);
                 PreparedStatement carStmt = conn.prepareStatement(updateCarSql)) {

                tripStmt.setString(1, vin);
                tripStmt.setDouble(2, trip.getDistanceKm());
                tripStmt.setDouble(3, trip.getFuelConsumedLitres());
                tripStmt.setDouble(4, trip.getAverageMileage());
                tripStmt.setTimestamp(5, Timestamp.valueOf(trip.getTripDate()));
                tripStmt.executeUpdate();

                int generatedTripId = 0;
                try (ResultSet keys = tripStmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedTripId = keys.getInt(1);
                        trip.setTripId(generatedTripId);
                    }
                }

                fuelStmt.setInt(1, generatedTripId);
                fuelStmt.setString(2, vin);
                fuelStmt.setDouble(3, trip.getFuelConsumedLitres());
                fuelStmt.setDouble(4, trip.getAverageMileage());
                fuelStmt.executeUpdate();

                carStmt.setDouble(1, updatedTotalDistance);
                carStmt.setString(2, vin);
                carStmt.executeUpdate();

                conn.commit();
                AppLogger.info("Trip transaction committed (Trip ID: " + generatedTripId + ")");
                return true;
            } catch (SQLException e) {
                conn.rollback();
                AppLogger.error("Trip transaction rolled back: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("TripDB save failed (offline fallback active): " + e.getMessage());
            return false;
        }
    }

    /**
     * Fetches trip history from MySQL.
     */
    public List<TripRecord> getTripHistory(String vin) {
        List<TripRecord> trips = new ArrayList<>();
        String sql = "SELECT trip_id, distance_km, fuel_consumed_litres, average_mileage, trip_date "
                + "FROM trip_history WHERE car_vin = ? ORDER BY trip_date DESC LIMIT 50";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("trip_id");
                    double dist = rs.getDouble("distance_km");
                    double fuel = rs.getDouble("fuel_consumed_litres");
                    double avg = rs.getDouble("average_mileage");
                    Timestamp ts = rs.getTimestamp("trip_date");
                    trips.add(new TripRecord(id, dist, fuel, avg, ts.toLocalDateTime()));
                }
            }
        } catch (DatabaseException | SQLException e) {
            AppLogger.warn("Could not query trip_history from MySQL: " + e.getMessage());
        }
        return trips;
    }
}
