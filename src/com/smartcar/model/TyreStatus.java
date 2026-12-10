package com.smartcar.model;

/**
 * Enumeration representing tyre pressure condition states.
 */
public enum TyreStatus {
    NORMAL("Normal"),
    LOW("Low Pressure Warning!"),
    CRITICAL("CRITICAL Low Pressure!"),
    HIGH("High Pressure Warning!");

    private final String message;

    TyreStatus(String message) {
        this.message = message;
    }

    public String getMessage() {
        return this.message;
    }
}
