package com.smartcar.model;

/**
 * Model class encapsulating the vehicle engine state.
 * Thread-safe getters and setters protect shared engine telemetry across monitoring threads.
 */
public class Engine {
    private boolean running;
    private double temperatureCelsius;
    private int rpm;
    private double oilLevelPercent;
    private double batteryHealthPercent;
    private EngineStatus status;

    public Engine() {
        this.running = false;
        this.temperatureCelsius = 25.0; // Ambient resting temperature
        this.rpm = 0;
        this.oilLevelPercent = 85.0;
        this.batteryHealthPercent = 92.0;
        this.status = EngineStatus.STOPPED;
    }

    public synchronized boolean isRunning() {
        return this.running;
    }

    public synchronized void setRunning(boolean running) {
        this.running = running;
        if (running) {
            this.rpm = 800; // Idle RPM
            this.temperatureCelsius = 90.0; // Operating temperature
            this.status = EngineStatus.RUNNING;
        } else {
            this.rpm = 0;
            this.temperatureCelsius = 35.0;
            this.status = EngineStatus.STOPPED;
        }
    }

    public synchronized double getTemperatureCelsius() {
        return this.temperatureCelsius;
    }

    public synchronized void setTemperatureCelsius(double temperatureCelsius) {
        this.temperatureCelsius = temperatureCelsius;
        if (this.running && temperatureCelsius > 105.0) {
            this.status = EngineStatus.OVERHEATED;
        } else if (this.running) {
            this.status = EngineStatus.RUNNING;
        }
    }

    public synchronized int getRpm() {
        return this.rpm;
    }

    public synchronized void setRpm(int rpm) {
        this.rpm = rpm;
    }

    public synchronized double getOilLevelPercent() {
        return this.oilLevelPercent;
    }

    public synchronized void setOilLevelPercent(double oilLevelPercent) {
        this.oilLevelPercent = Math.max(0.0, Math.min(100.0, oilLevelPercent));
    }

    public synchronized double getBatteryHealthPercent() {
        return this.batteryHealthPercent;
    }

    public synchronized void setBatteryHealthPercent(double batteryHealthPercent) {
        this.batteryHealthPercent = Math.max(0.0, Math.min(100.0, batteryHealthPercent));
    }

    public synchronized EngineStatus getStatus() {
        return this.status;
    }

    public synchronized void setStatus(EngineStatus status) {
        this.status = status;
    }
}
