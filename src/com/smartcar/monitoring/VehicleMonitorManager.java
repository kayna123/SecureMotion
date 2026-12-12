package com.smartcar.monitoring;

import com.smartcar.database.VehicleDAO;
import com.smartcar.drowsiness.DriverDrowsinessSystem;
import com.smartcar.logging.AppLogger;
import com.smartcar.maintenance.TyrePressureMonitoringSystem;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.safety.SpeedLimitSystem;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Coordinates all background monitoring threads using ScheduledExecutorService
 * and ExecutorService. Starts when the engine starts and shuts down gracefully
 * when the engine stops or the application exits.
 */
public class VehicleMonitorManager {
    private final Car car;
    private final AlertManager alertManager;
    private final DriverDrowsinessSystem drowsinessSystem;
    private final TyrePressureMonitoringSystem tpms;
    private final SpeedLimitSystem speedLimitSystem;
    private final VehicleDAO vehicleDAO;

    private final AtomicBoolean monitoringActive = new AtomicBoolean(false);
    private final AtomicBoolean lowFuelAlertRaised = new AtomicBoolean(false);
    private final AtomicInteger monitorCycles = new AtomicInteger(0);

    private ScheduledExecutorService scheduler;
    private ExecutorService dbExecutor;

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
        this.vehicleDAO = new VehicleDAO();
    }

    /**
     * Starts background monitoring tasks safely, preventing duplicate thread pools.
     */
    public synchronized void startMonitoring() {
        if (!car.getEngine().isRunning()) {
            AppLogger.warn("Attempted to start monitoring while engine is OFF.");
            return;
        }
        if (!monitoringActive.compareAndSet(false, true)) {
            AppLogger.info("Background monitoring already active; duplicate start prevented.");
            return;
        }

        scheduler = Executors.newScheduledThreadPool(3, runnable -> {
            Thread t = new Thread(runnable, "CarMonitor-Worker");
            t.setDaemon(true);
            return t;
        });

        dbExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread t = new Thread(runnable, "CarDB-Logger");
            t.setDaemon(true);
            return t;
        });

        // Task 1: Vehicle Monitoring (Speed, Fuel, Engine Status, Movement)
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (!car.getEngine().isRunning()) {
                    return;
                }
                monitorVehicleState();
            } catch (Exception e) {
                AppLogger.error("VehicleMonitor error: " + e.getMessage());
            }
        }, 1, 2, TimeUnit.SECONDS);

        // Task 2: Driver Drowsiness Monitoring
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (!car.getEngine().isRunning()) {
                    return;
                }
                drowsinessSystem.tickBackgroundMonitor();
            } catch (Exception e) {
                AppLogger.error("DrowsinessMonitor error: " + e.getMessage());
            }
        }, 1, 1, TimeUnit.SECONDS);

        // Task 3: Tyre Pressure Monitoring
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (!car.getEngine().isRunning()) {
                    return;
                }
                tpms.evaluateTyreAlerts(false, true);
            } catch (Exception e) {
                AppLogger.error("TyreMonitor error: " + e.getMessage());
            }
        }, 1, 3, TimeUnit.SECONDS);

        // Task 4: Asynchronous Database Logging
        scheduler.scheduleAtFixedRate(() -> {
            if (dbExecutor != null && !dbExecutor.isShutdown()) {
                dbExecutor.submit(() -> {
                    alertManager.flushPendingAlertsToDatabase();
                    if (car.getEngine().isRunning()) {
                        vehicleDAO.saveVehicleLog(car);
                    }
                });
            }
        }, 2, 4, TimeUnit.SECONDS);

        AppLogger.info("Background monitoring started (ScheduledExecutorService + ExecutorService).");
    }

    private void monitorVehicleState() {
        monitorCycles.incrementAndGet();

        // Monitor overspeeding without spamming duplicate alerts
        speedLimitSystem.evaluateSpeed(false);

        // Monitor fuel level with duplicate suppression
        if (car.getFuelTank().isLowFuel()) {
            if (lowFuelAlertRaised.compareAndSet(false, true)) {
                alertManager.raiseAlert(
                        "LOW_FUEL",
                        AlertSeverity.HIGH,
                        String.format("Low fuel detected: %.1f%% remaining.", car.getFuelTank().getFuelPercentage()));
            }
        } else {
            lowFuelAlertRaised.set(false);
        }

        // Simulate realistic small fuel consumption and distance progression if moving
        if (car.isMoving()) {
            double speed = car.getCurrentSpeed();
            double deltaKm = speed / 3600.0 * 2.0; // 2 seconds of movement
            double deltaFuel = deltaKm / 15.0;     // ~15 km/L baseline
            car.recordTripSegment(deltaKm, deltaFuel);
        }
    }

    /**
     * Gracefully shuts down all monitoring executors and flushes remaining queued alerts.
     */
    public synchronized void stopMonitoring() {
        if (!monitoringActive.compareAndSet(true, false)) {
            return;
        }

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
                AppLogger.warn("Interrupted while stopping monitoring scheduler.");
            }
        }

        if (dbExecutor != null) {
            // Flush any final queued alerts before shutting down DB logger
            dbExecutor.submit(() -> alertManager.flushPendingAlertsToDatabase());
            dbExecutor.shutdown();
            try {
                if (!dbExecutor.awaitTermination(3, TimeUnit.SECONDS)) {
                    dbExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                dbExecutor.shutdownNow();
                Thread.currentThread().interrupt();
                AppLogger.warn("Interrupted while stopping DB logging executor.");
            }
        }

        AppLogger.info("All background monitoring tasks shut down gracefully.");
    }

    public boolean isMonitoringActive() {
        return monitoringActive.get();
    }

    public int getMonitorCycles() {
        return monitorCycles.get();
    }
}
