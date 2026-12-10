package com.smartcar.model;

/**
 * Enumeration representing detailed operational states of the vehicle engine.
 */
public enum EngineStatus {
    STOPPED("Engine Off"),
    RUNNING("Running Normally"),
    OVERHEATED("Overheated - Check Cooling"),
    EMERGENCY_SHUTDOWN("Emergency Shutdown");

    private final String description;

    EngineStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return this.description;
    }
}
