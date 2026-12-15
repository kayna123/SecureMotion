package com.smartcar.features;

/**
 * Simple base class shared by vehicle subsystems.
 */
public abstract class BaseCarSystem {
    protected final String systemName;
    protected boolean active;
    protected boolean alertTriggered;

    public BaseCarSystem(String systemName) {
        this.systemName = systemName;
    }

    public boolean isAlertTriggered() {
        return this.alertTriggered;
    }
}
