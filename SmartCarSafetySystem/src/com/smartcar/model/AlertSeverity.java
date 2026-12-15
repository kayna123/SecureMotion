package com.smartcar.model;

/**
 * Enumeration representing alert priority levels.
 * Higher priority values indicate more urgent alerts.
 */
public enum AlertSeverity {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    CRITICAL(4);

    private final int priorityLevel;

    AlertSeverity(int priorityLevel) {
        this.priorityLevel = priorityLevel;
    }

    public int getPriorityLevel() {
        return this.priorityLevel;
    }
}
