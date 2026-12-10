package com.smartcar.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a vehicle safety alert.
 * Implements Comparable so critical alerts are processed first in a PriorityQueue.
 */
public class SafetyAlert implements Comparable<SafetyAlert> {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String alertType;
    private final AlertSeverity severity;
    private final String message;
    private final double vehicleSpeed;
    private final LocalDateTime timestamp;

    public SafetyAlert(String alertType, AlertSeverity severity, String message, double vehicleSpeed) {
        this.alertType = alertType;
        this.severity = severity;
        this.message = message;
        this.vehicleSpeed = vehicleSpeed;
        this.timestamp = LocalDateTime.now();
    }

    public SafetyAlert(String alertType, AlertSeverity severity, String message, double vehicleSpeed, LocalDateTime timestamp) {
        this.alertType = alertType;
        this.severity = severity;
        this.message = message;
        this.vehicleSpeed = vehicleSpeed;
        this.timestamp = timestamp;
    }

    public String getAlertType() {
        return this.alertType;
    }

    public AlertSeverity getSeverity() {
        return this.severity;
    }

    public String getMessage() {
        return this.message;
    }

    public double getVehicleSpeed() {
        return this.vehicleSpeed;
    }

    public LocalDateTime getTimestamp() {
        return this.timestamp;
    }

    public String getFormattedTimestamp() {
        return this.timestamp.format(FORMATTER);
    }

    /**
     * Higher severity comes first; for equal severity, earlier timestamp comes first.
     */
    @Override
    public int compareTo(SafetyAlert other) {
        int severityCompare = Integer.compare(other.severity.getPriorityLevel(), this.severity.getPriorityLevel());
        if (severityCompare != 0) {
            return severityCompare;
        }
        return this.timestamp.compareTo(other.timestamp);
    }

    @Override
    public String toString() {
        return String.format("[%s] [%s] %s - %s (Speed: %.1f km/h)",
                getFormattedTimestamp(), this.severity, this.alertType, this.message, this.vehicleSpeed);
    }
}
