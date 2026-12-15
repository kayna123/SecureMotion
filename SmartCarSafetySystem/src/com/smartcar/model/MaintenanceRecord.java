package com.smartcar.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a vehicle maintenance or service inspection record.
 */
public class MaintenanceRecord {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String component;
    private final String status;
    private final String recommendation;
    private final double odometerKm;
    private final LocalDateTime recordDate;

    public MaintenanceRecord(String component, String status, String recommendation, double odometerKm) {
        this.component = component;
        this.status = status;
        this.recommendation = recommendation;
        this.odometerKm = odometerKm;
        this.recordDate = LocalDateTime.now();
    }

    public MaintenanceRecord(String component, String status, String recommendation, double odometerKm, LocalDateTime recordDate) {
        this.component = component;
        this.status = status;
        this.recommendation = recommendation;
        this.odometerKm = odometerKm;
        this.recordDate = recordDate;
    }

    public String getComponent() {
        return this.component;
    }

    public String getStatus() {
        return this.status;
    }

    public String getRecommendation() {
        return this.recommendation;
    }

    public double getOdometerKm() {
        return this.odometerKm;
    }

    public LocalDateTime getRecordDate() {
        return this.recordDate;
    }

    public String getFormattedDate() {
        return this.recordDate.format(FORMATTER);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) @ %.1f km -> %s",
                getFormattedDate(), this.component, this.status, this.odometerKm, this.recommendation);
    }
}
