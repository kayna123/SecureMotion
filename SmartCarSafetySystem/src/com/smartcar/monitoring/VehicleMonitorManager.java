package com.smartcar.monitoring;

import com.smartcar.database.CarDAO;
import com.smartcar.database.DBConnection;
import com.smartcar.features.DriverDrowsinessSystem;
import com.smartcar.features.SpeedLimitSystem;
import com.smartcar.features.TyrePressureMonitoringSystem;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.util.AppLogger;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Simple multithreading coordinator using a single ScheduledExecutorService
 * and lambda expressions for background safety & telemetry tasks.
 */
public class VehicleMonitorManager {
    private final Car car;
    private final AlertManager alertManager;
    private final DriverDrowsinessSystem drowsinessSystem;
    private final TyrePressureMonitoringSystem tpms;
    private final SpeedLimitSystem speedLimitSystem;
    private final CarDAO carDAO = new CarDAO();

    private volatile boolean monitoringActive = false;
    private boolean lowFuelAlertRaised = false;
    private int monitorCycles = 0;
    private ScheduledExecutorService scheduler;

    public VehicleMonitorManager(
            Car car,
            AlertManager alertManager,
            DriverDrowsinessSystem drowsinessSystem,
            TyrePressureMonitoringSystem tpms,
            SpeedLimitSystem speedLimitSystem) {
        this.car = car;
        this.alertManager = alertManager;
        this.drowsinessSystem = drowsinessSystem;
        this.tpms = tpms;
        this.speedLimitSystem = speedLimitSystem;
    }

    public synchronized void startMonitoring() {
        if (!car.getEngine().isRunning()) {
            AppLogger.warn("Attempted to start monitoring while engine is OFF.");
            return;
        }
        if (monitoringActive) {
            AppLogger.info("Background monitoring already active; duplicate start prevented.");
            return;
        }

        monitoringActive = true;

        // Lambda ThreadFactory creates daemon worker threads
        scheduler = Executors.newScheduledThreadPool(2, task -> {
            Thread t = new Thread(task, "CarMonitor-Worker");
            t.setDaemon(true);
            return t;
        });

        // Schedule background safety tasks using lambda expressions
        scheduleEvery(1, 2, () -> monitorVehicleState());
        scheduleEvery(1, 1, () -> drowsinessSystem.tickBackgroundMonitor());
        scheduleEvery(1, 3, () -> tpms.evaluateTyreAlerts(false, true));
        scheduleEvery(2, 5, () -> syncToDatabase());

        AppLogger.info("Background monitoring started (ScheduledExecutorService).");
    }

    private void scheduleEvery(long initialDelaySec, long periodSec, Runnable task) {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (car.getEngine().isRunning()) {
                    task.run();
                }
            } catch (Exception e) {
                AppLogger.error("Monitor task error: " + e.getMessage());
            }
        }, initialDelaySec, periodSec, TimeUnit.SECONDS);
    }

    private synchronized void monitorVehicleState() {
        monitorCycles++;
        speedLimitSystem.evaluateSpeed(false);

        if (car.getFuelTank().isLowFuel()) {
            if (!lowFuelAlertRaised) {
                lowFuelAlertRaised = true;
                alertManager.raiseAlert(
                        "LOW_FUEL",
                        AlertSeverity.HIGH,
                        String.format("Low fuel detected: %.1f%% remaining.", car.getFuelTank().getFuelPercentage()));
            }
        } else {
            lowFuelAlertRaised = false;
        }

        if (car.isMoving()) {
            double deltaKm = car.getCurrentSpeed() / 3600.0 * 2.0;
            double deltaFuel = deltaKm / 15.0;
            car.recordTripSegment(deltaKm, deltaFuel);
        }
    }

    private void syncToDatabase() {
        if (DBConnection.isOfflineMode()) {
            return;
        }
        alertManager.flushPendingAlertsToDatabase();
        carDAO.saveVehicleLog(car);
    }

    public synchronized void stopMonitoring() {
        if (!monitoringActive) {
            return;
        }
        monitoringActive = false;

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        alertManager.flushPendingAlertsToDatabase();
        AppLogger.info("All background monitoring tasks shut down gracefully.");
    }

    public boolean isMonitoringActive() {
        return monitoringActive;
    }

    public synchronized int getMonitorCycles() {
        return monitorCycles;
    }
}
