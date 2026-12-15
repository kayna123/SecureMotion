package com.smartcar.model;

/**
 * Enumeration representing simulated driver eye state for drowsiness monitoring.
 */
public enum EyeStatus {
    OPEN("Driver Alert - Eyes Open"),
    CLOSED("Eyes Closed");

    private final String description;

    EyeStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return this.description;
    }
}
