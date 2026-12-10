package com.smartcar.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class storing distance, fuel consumed, and average mileage for a trip.
 */
public class TripRecord {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int tripId;
    private final double distanceKm;
    private final double fuelConsumedLitres;
    private final double averageMileage;
    private final LocalDateTime tripDate;

    public TripRecord(double distanceKm, double fuelConsumedLitres) {
        this.distanceKm = Math.max(0.0, distanceKm);
        this.fuelConsumedLitres = Math.max(0.0, fuelConsumedLitres);
        this.averageMileage = calculateMileage(this.distanceKm, this.fuelConsumedLitres);
        this.tripDate = LocalDateTime.now();
    }

    public TripRecord(int tripId, double distanceKm, double fuelConsumedLitres, double averageMileage, LocalDateTime tripDate) {
        this.tripId = tripId;
        this.distanceKm = distanceKm;
        this.fuelConsumedLitres = fuelConsumedLitres;
        this.averageMileage = averageMileage;
        this.tripDate = tripDate;
    }

    public static double calculateMileage(double distanceKm, double fuelConsumedLitres) {
        if (fuelConsumedLitres <= 0.0) {
            return 0.0; // Avoid division by zero
        }
        return distanceKm / fuelConsumedLitres;
    }

    public int getTripId() {
        return this.tripId;
    }

    public void setTripId(int tripId) {
        this.tripId = tripId;
    }

    public double getDistanceKm() {
        return this.distanceKm;
    }

    public double getFuelConsumedLitres() {
        return this.fuelConsumedLitres;
    }

    public double getAverageMileage() {
        return this.averageMileage;
    }

    public LocalDateTime getTripDate() {
        return this.tripDate;
    }

    public String getFormattedDate() {
        return this.tripDate.format(FORMATTER);
    }

    @Override
    public String toString() {
        return String.format("[%s] Distance: %.1f km | Fuel: %.2f L | Avg Mileage: %.2f km/L",
                getFormattedDate(), this.distanceKm, this.fuelConsumedLitres, this.averageMileage);
    }
}
