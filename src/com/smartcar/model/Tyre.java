package com.smartcar.model;

/**
 * Model class representing a single vehicle tyre.
 * Supports configurable normal, low, and critical PSI thresholds with thread-safe access.
 */
public class Tyre {
    public static final double MIN_RECOMMENDED_PSI = 30.0;
    public static final double MAX_RECOMMENDED_PSI = 35.0;

    private final String position;
    private double currentPressurePsi;
    private double criticalLowThreshold = 22.0;
    private double minNormalThreshold = MIN_RECOMMENDED_PSI;
    private double maxNormalThreshold = MAX_RECOMMENDED_PSI;

    public Tyre(String position, double initialPressure) {
        this.position = position;
        this.currentPressurePsi = initialPressure;
    }

    public String getPosition() {
        return this.position;
    }

    public synchronized double getCurrentPressurePsi() {
        return this.currentPressurePsi;
    }

    public synchronized void setCurrentPressurePsi(double currentPressurePsi) {
        this.currentPressurePsi = currentPressurePsi;
    }

    public synchronized void configureThresholds(double criticalLow, double minNormal, double maxNormal) {
        this.criticalLowThreshold = criticalLow;
        this.minNormalThreshold = minNormal;
        this.maxNormalThreshold = maxNormal;
    }

    public synchronized double getCriticalLowThreshold() {
        return this.criticalLowThreshold;
    }

    public synchronized double getMinNormalThreshold() {
        return this.minNormalThreshold;
    }

    public synchronized double getMaxNormalThreshold() {
        return this.maxNormalThreshold;
    }

    public synchronized boolean isCriticalPressure() {
        return this.currentPressurePsi < this.criticalLowThreshold;
    }

    public synchronized boolean isLowPressure() {
        return this.currentPressurePsi < this.minNormalThreshold;
    }

    public synchronized boolean isHighPressure() {
        return this.currentPressurePsi > this.maxNormalThreshold;
    }

    public synchronized boolean isNormalPressure() {
        return !isLowPressure() && !isHighPressure();
    }

    public synchronized TyreStatus getTyreStatus() {
        if (isCriticalPressure()) {
            return TyreStatus.CRITICAL;
        } else if (isLowPressure()) {
            return TyreStatus.LOW;
        } else if (isHighPressure()) {
            return TyreStatus.HIGH;
        } else {
            return TyreStatus.NORMAL;
        }
    }

    public synchronized String getPressureStatus() {
        return getTyreStatus().getMessage();
    }
}
