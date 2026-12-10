package com.smartcar.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Master domain entity representing the complete Smart Car.
 * Acts as the thread-safe single source of truth for the vehicle's operational state.
 */
public class Car {
    private final String vin;
    private String modelName;
    private String driverName;
    private boolean unlocked;
    private boolean childLockEnabled;
    private double currentSpeed; // in km/h
    private double speedLimit;   // in km/h (default 80 km/h)
    private double kilometersSinceLastService;
    private double totalDistanceKm;
    private double currentTripDistanceKm;
    private double currentTripFuelLitres;

    // Advanced safety state fields
    private EyeStatus eyeStatus;
    private int eyeClosureSeconds;
    private int drowsinessThresholdSeconds;
    private int speedViolationCount;
    private boolean speedViolationActive;
    private EmergencyContact emergencyContact;

    // Aggregated component models
    private final Engine engine;
    private final FuelTank fuelTank;
    private Gear currentGear;
    private final Door[] doors;
    private final SideMirror leftMirror;
    private final SideMirror rightMirror;
    private final Headlight headlights;
    private final Tyre[] tyres;
    private final Airbag airbag;
    private final Wiper frontWiper;
    private final Wiper rearWiper;
    private final Trunk trunk;
    private final AirConditioner airConditioner;
    private final Heater heater;
    private final Seatbelt driverSeatbelt;

    public Car() {
        this.vin = "SC2026-JAVA-9988";
        this.modelName = "SmartCar Sedan GT";
        this.driverName = "Angel";
        this.unlocked = false;
        this.childLockEnabled = false;
        this.currentSpeed = 0.0;
        this.speedLimit = 80.0; // Default speed limit
        this.kilometersSinceLastService = 4200.0; // Initial simulated mileage
        this.totalDistanceKm = 14200.0;
        this.currentTripDistanceKm = 0.0;
        this.currentTripFuelLitres = 0.0;

        this.eyeStatus = EyeStatus.OPEN;
        this.eyeClosureSeconds = 0;
        this.drowsinessThresholdSeconds = 3;
        this.speedViolationCount = 0;
        this.speedViolationActive = false;
        this.emergencyContact = new EmergencyContact("Mokshika Sharma", "Emergency Contact", "+91-9876543210");

        this.engine = new Engine();
        this.fuelTank = new FuelTank();
        this.currentGear = Gear.PARK;

        this.doors = new Door[] {
            new Door("Front Left (Driver)", false),
            new Door("Front Right (Passenger)", false),
            new Door("Rear Left", true),
            new Door("Rear Right", true)
        };

        this.leftMirror = new SideMirror("Driver Side (Left)");
        this.rightMirror = new SideMirror("Passenger Side (Right)");
        this.headlights = new Headlight();

        this.tyres = new Tyre[] {
            new Tyre("Front Left", 32.5),
            new Tyre("Front Right", 32.0),
            new Tyre("Rear Left", 33.0),
            new Tyre("Rear Right", 32.8)
        };

        this.airbag = new Airbag();
        this.frontWiper = new Wiper("Front Windshield");
        this.rearWiper = new Wiper("Rear Windshield");
        this.trunk = new Trunk();
        this.airConditioner = new AirConditioner();
        this.heater = new Heater();
        this.driverSeatbelt = new Seatbelt();
    }

    public String getVin() {
        return this.vin;
    }

    public synchronized String getModelName() {
        return this.modelName;
    }

    public synchronized void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public synchronized String getDriverName() {
        return this.driverName;
    }

    public synchronized void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public synchronized boolean isUnlocked() {
        return this.unlocked;
    }

    public synchronized void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
        for (Door door : this.doors) {
            door.setLocked(!unlocked);
        }
        this.trunk.setLocked(!unlocked);
    }

    public synchronized boolean isChildLockEnabled() {
        return this.childLockEnabled;
    }

    public synchronized void setChildLockEnabled(boolean childLockEnabled) {
        this.childLockEnabled = childLockEnabled;
    }

    public synchronized double getCurrentSpeed() {
        return this.currentSpeed;
    }

    public synchronized void setCurrentSpeed(double currentSpeed) {
        if (currentSpeed < 0.0) {
            this.currentSpeed = 0.0;
        } else {
            this.currentSpeed = currentSpeed;
        }
    }

    public synchronized double getSpeedLimit() {
        return this.speedLimit;
    }

    public synchronized void setSpeedLimit(double speedLimit) {
        this.speedLimit = speedLimit;
    }

    public synchronized double getKilometersSinceLastService() {
        return this.kilometersSinceLastService;
    }

    public synchronized void setKilometersSinceLastService(double km) {
        this.kilometersSinceLastService = Math.max(0.0, km);
    }

    public synchronized void addKilometers(double km) {
        if (km > 0) {
            this.kilometersSinceLastService += km;
            this.totalDistanceKm += km;
            this.currentTripDistanceKm += km;
        }
    }

    public synchronized double getTotalDistanceKm() {
        return this.totalDistanceKm;
    }

    public synchronized double getCurrentTripDistanceKm() {
        return this.currentTripDistanceKm;
    }

    public synchronized double getCurrentTripFuelLitres() {
        return this.currentTripFuelLitres;
    }

    public synchronized void recordTripSegment(double distanceKm, double fuelLitres) {
        if (distanceKm > 0) {
            addKilometers(distanceKm);
        }
        if (fuelLitres > 0) {
            this.currentTripFuelLitres += fuelLitres;
            this.fuelTank.consumeLitres(fuelLitres);
        }
    }

    public synchronized void resetCurrentTrip() {
        this.currentTripDistanceKm = 0.0;
        this.currentTripFuelLitres = 0.0;
    }

    public synchronized EyeStatus getEyeStatus() {
        return this.eyeStatus;
    }

    public synchronized void setEyeStatus(EyeStatus eyeStatus) {
        this.eyeStatus = eyeStatus;
        if (eyeStatus == EyeStatus.OPEN) {
            this.eyeClosureSeconds = 0;
        }
    }

    public synchronized int getEyeClosureSeconds() {
        return this.eyeClosureSeconds;
    }

    public synchronized void setEyeClosureSeconds(int eyeClosureSeconds) {
        this.eyeClosureSeconds = Math.max(0, eyeClosureSeconds);
    }

    public synchronized int getDrowsinessThresholdSeconds() {
        return this.drowsinessThresholdSeconds;
    }

    public synchronized void setDrowsinessThresholdSeconds(int thresholdSeconds) {
        if (thresholdSeconds >= 1) {
            this.drowsinessThresholdSeconds = thresholdSeconds;
        }
    }

    public synchronized int getSpeedViolationCount() {
        return this.speedViolationCount;
    }

    public synchronized void incrementSpeedViolationCount() {
        this.speedViolationCount++;
    }

    public synchronized boolean isSpeedViolationActive() {
        return this.speedViolationActive;
    }

    public synchronized void setSpeedViolationActive(boolean speedViolationActive) {
        this.speedViolationActive = speedViolationActive;
    }

    public synchronized EmergencyContact getEmergencyContact() {
        return this.emergencyContact;
    }

    public synchronized void setEmergencyContact(EmergencyContact emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public synchronized boolean isMoving() {
        return this.currentSpeed > 0.0;
    }

    /**
     * Returns a HashMap snapshot of vehicle component statuses (Collections usage).
     */
    public synchronized Map<String, String> getComponentInfoMap() {
        Map<String, String> info = new HashMap<>();
        info.put("VIN", this.vin);
        info.put("Model", this.modelName);
        info.put("Driver", this.driverName);
        info.put("Engine Status", this.engine.getStatus().name());
        info.put("Engine Temp", String.format("%.1f C", this.engine.getTemperatureCelsius()));
        info.put("Oil Level", String.format("%.1f%%", this.engine.getOilLevelPercent()));
        info.put("Battery Health", String.format("%.1f%%", this.engine.getBatteryHealthPercent()));
        info.put("Gear", GearType.fromGear(this.currentGear).name());
        info.put("Speed", String.format("%.1f km/h", this.currentSpeed));
        info.put("Fuel", String.format("%.1f%%", this.fuelTank.getFuelPercentage()));
        info.put("Eye Status", this.eyeStatus.name());
        return info;
    }

    public Engine getEngine() {
        return this.engine;
    }

    public FuelTank getFuelTank() {
        return this.fuelTank;
    }

    public synchronized Gear getCurrentGear() {
        return this.currentGear;
    }

    public synchronized void setCurrentGear(Gear currentGear) {
        this.currentGear = currentGear;
    }

    public Door[] getDoors() {
        return this.doors;
    }

    public SideMirror getLeftMirror() {
        return this.leftMirror;
    }

    public SideMirror getRightMirror() {
        return this.rightMirror;
    }

    public Headlight getHeadlights() {
        return this.headlights;
    }

    public Tyre[] getTyres() {
        return this.tyres;
    }

    public Airbag getAirbag() {
        return this.airbag;
    }

    public Wiper getFrontWiper() {
        return this.frontWiper;
    }

    public Wiper getRearWiper() {
        return this.rearWiper;
    }

    public Trunk getTrunk() {
        return this.trunk;
    }

    public AirConditioner getAirConditioner() {
        return this.airConditioner;
    }

    public Heater getHeater() {
        return this.heater;
    }

    public Seatbelt getDriverSeatbelt() {
        return this.driverSeatbelt;
    }
}
