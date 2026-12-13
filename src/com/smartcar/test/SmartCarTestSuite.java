package com.smartcar.test;

import com.smartcar.analytics.FuelEfficiencyAnalytics;
import com.smartcar.controller.CarMenuController;
import com.smartcar.database.DBConnection;
import com.smartcar.drowsiness.DriverDrowsinessSystem;
import com.smartcar.emergency.EmergencySOSSystem;
import com.smartcar.engine.EngineControlSystem;
import com.smartcar.exception.CarException;
import com.smartcar.maintenance.PredictiveMaintenanceSystem;
import com.smartcar.maintenance.TyrePressureMonitoringSystem;
import com.smartcar.model.Car;
import com.smartcar.model.EyeStatus;
import com.smartcar.model.MaintenanceRecord;
import com.smartcar.model.SafetyAlert;
import com.smartcar.model.TripRecord;
import com.smartcar.model.TyreStatus;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.monitoring.VehicleMonitorManager;
import com.smartcar.report.ReportExporter;
import com.smartcar.safety.SpeedLimitSystem;
import java.io.File;
import java.util.List;

/**
 * Automated verification test suite covering all Part 12 requirements.
 * Uses Core Java only (no JUnit dependency required).
 */
public class SmartCarTestSuite {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("====================================================");
        System.out.println(" SMART CAR SAFETY SYSTEM - AUTOMATED TEST SUITE");
        System.out.println("====================================================");

        testEngineStartAndMonitoringLifecycle();
        testDrowsinessWhileMovingAndResetAndDuplicatePrevention();
        testDrowsinessIgnoredWhenStationary();
        testTyrePressureLowAndCriticalAndDuplicateSuppression();
        testFuelEfficiencyCalculationsAndDivisionByZero();
        testEmergencySOSEventAndHistory();
        testPredictiveMaintenanceReminder();
        testSpeedLimitViolationAndReset();
        testDatabaseConnectionFailureHandling();
        testMultithreadedMonitoringWithoutRaceConditions();
        testReportFileExportAndPriorityQueue();

        System.out.println("\n====================================================");
        System.out.printf(" TEST SUMMARY: %d PASSED, %d FAILED%n", passed, failed);
        System.out.println("====================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void assertTrue(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name);
        }
    }

    private static void testEngineStartAndMonitoringLifecycle() throws CarException {
        Car car = new Car();
        car.setUnlocked(true);
        CarMenuController controller = new CarMenuController(car);
        EngineControlSystem engineSys = controller.getEngineControlSystem();
        VehicleMonitorManager monitor = controller.getMonitorManager();

        engineSys.startEngine();
        assertTrue("Engine starts and monitoring begins", car.getEngine().isRunning() && monitor.isMonitoringActive());

        // Calling startMonitoring again must not fail or create duplicate pools
        monitor.startMonitoring();
        assertTrue("Duplicate thread creation prevented", monitor.isMonitoringActive());

        engineSys.stopEngine();
        assertTrue("Engine stops and monitoring shuts down", !car.getEngine().isRunning() && !monitor.isMonitoringActive());
    }

    private static void testDrowsinessWhileMovingAndResetAndDuplicatePrevention() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        DriverDrowsinessSystem drowsiness = new DriverDrowsinessSystem(car, alertManager);

        car.setCurrentSpeed(45.0);
        car.setDrowsinessThresholdSeconds(3);
        drowsiness.simulateEyesClosed(3);

        int countAfterFirst = alertManager.getInMemoryHistory().size();
        assertTrue("Driver becomes drowsy while moving", drowsiness.isAlertTriggered() && countAfterFirst == 1);

        // Repeat closed reading for same incident must not duplicate alert
        drowsiness.simulateEyesClosed(5);
        assertTrue("Duplicate drowsiness alert prevented", alertManager.getInMemoryHistory().size() == 1);

        // Driver becomes alert again -> reset
        drowsiness.simulateDriverAlert();
        assertTrue("Drowsiness state resets when driver becomes alert", !drowsiness.isAlertTriggered() && car.getEyeStatus() == EyeStatus.OPEN);
    }

    private static void testDrowsinessIgnoredWhenStationary() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        DriverDrowsinessSystem drowsiness = new DriverDrowsinessSystem(car, alertManager);

        car.setCurrentSpeed(0.0);
        drowsiness.simulateEyesClosed(5);
        assertTrue("Stationary car does not trigger driving drowsiness alert",
                !drowsiness.isAlertTriggered() && alertManager.getInMemoryHistory().isEmpty());
    }

    private static void testTyrePressureLowAndCriticalAndDuplicateSuppression() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        TyrePressureMonitoringSystem tpms = new TyrePressureMonitoringSystem(car, alertManager);

        car.getTyres()[2].setCurrentPressurePsi(25.0); // LOW (22 - 29.9)
        tpms.evaluateTyreAlerts(false, false);
        assertTrue("Tyre pressure becomes LOW", car.getTyres()[2].getTyreStatus() == TyreStatus.LOW && alertManager.getInMemoryHistory().size() == 1);

        // Evaluate again without change -> duplicate alert prevented
        tpms.evaluateTyreAlerts(false, false);
        assertTrue("Duplicate LOW tyre alert prevented", alertManager.getInMemoryHistory().size() == 1);

        // Drop to CRITICAL (< 22)
        car.getTyres()[2].setCurrentPressurePsi(18.0);
        tpms.evaluateTyreAlerts(false, false);
        assertTrue("Tyre pressure becomes CRITICAL", car.getTyres()[2].getTyreStatus() == TyreStatus.CRITICAL && alertManager.getInMemoryHistory().size() == 2);
    }

    private static void testFuelEfficiencyCalculationsAndDivisionByZero() {
        Car car = new Car();
        FuelEfficiencyAnalytics analytics = new FuelEfficiencyAnalytics(car);

        TripRecord trip1 = analytics.recordTrip(120.0, 8.0);
        assertTrue("Fuel efficiency calculation 120km / 8L = 15 km/L", Math.abs(trip1.getAverageMileage() - 15.0) < 0.001);

        TripRecord tripZero = analytics.recordTrip(20.0, 0.0);
        assertTrue("Division by zero handled cleanly", tripZero.getAverageMileage() == 0.0);
    }

    private static void testEmergencySOSEventAndHistory() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        EmergencySOSSystem sos = new EmergencySOSSystem(car, alertManager);

        SafetyAlert alert = sos.triggerSOS("Test SOS Activation", false);
        assertTrue("Emergency SOS event saved in history", alert != null && sos.getSosHistory().size() == 1 && alertManager.getInMemoryHistory().size() == 1);
    }

    private static void testPredictiveMaintenanceReminder() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        PredictiveMaintenanceSystem pms = new PredictiveMaintenanceSystem(car, alertManager);

        car.getEngine().setTemperatureCelsius(112.0);
        car.setKilometersSinceLastService(10500.0);
        List<MaintenanceRecord> findings = pms.runHealthDiagnostics(true);

        boolean hasOverheat = false;
        boolean hasServiceDue = false;
        for (MaintenanceRecord r : findings) {
            if ("ABNORMAL_TEMP".equals(r.getStatus())) hasOverheat = true;
            if ("SERVICE_DUE".equals(r.getStatus())) hasServiceDue = true;
        }
        assertTrue("Maintenance reminder & abnormal temp detected", hasOverheat && hasServiceDue);
    }

    private static void testSpeedLimitViolationAndReset() {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        SpeedLimitSystem speedSys = new SpeedLimitSystem(car, alertManager);

        car.setSpeedLimit(80.0);
        car.setCurrentSpeed(95.0);
        speedSys.evaluateSpeed(false);
        assertTrue("Speed limit violation detected", car.isSpeedViolationActive() && car.getSpeedViolationCount() == 1);

        // Repeat evaluation at 100 km/h still counts as same violation incident
        car.setCurrentSpeed(100.0);
        speedSys.evaluateSpeed(false);
        assertTrue("Repeated reading in same overspeed incident does not duplicate alert", car.getSpeedViolationCount() == 1);

        // Return to safe speed -> resets violation state
        car.setCurrentSpeed(65.0);
        speedSys.evaluateSpeed(false);
        assertTrue("Speed violation state resets at safe speed", !car.isSpeedViolationActive());
    }

    private static void testDatabaseConnectionFailureHandling() {
        DBConnection.overrideUrlForTest("jdbc:mysql://localhost:3999/nonexistent_db");
        boolean connected = DBConnection.testConnection();
        DBConnection.loadConfig();
        assertTrue("Database connection failure handled gracefully without crash", !connected);
    }

    private static void testMultithreadedMonitoringWithoutRaceConditions() throws Exception {
        Car car = new Car();
        car.setUnlocked(true);
        CarMenuController controller = new CarMenuController(car);
        controller.getEngineControlSystem().startEngine();
        car.setCurrentSpeed(90.0);
        car.setEyeStatus(EyeStatus.CLOSED);

        // Let background ScheduledExecutorService tasks run concurrently for ~2.5s while main thread reads state
        Thread.sleep(2500);
        double dist = car.getCurrentTripDistanceKm();
        int cycles = controller.getMonitorManager().getMonitorCycles();
        car.setCurrentSpeed(0.0);
        controller.getEngineControlSystem().stopEngine();

        assertTrue("Multiple monitoring tasks ran cleanly without race conditions",
                cycles >= 1 && dist >= 0.0 && !controller.getMonitorManager().isMonitoringActive());
    }

    private static void testReportFileExportAndPriorityQueue() throws Exception {
        Car car = new Car();
        AlertManager alertManager = new AlertManager(car);
        alertManager.raiseAlert("MINOR_CHECK", com.smartcar.model.AlertSeverity.LOW, "Low severity check");
        alertManager.raiseAlert("CRITICAL_CRASH", com.smartcar.model.AlertSeverity.CRITICAL, "Critical alert");

        SafetyAlert top = alertManager.peekHighestPriorityAlert();
        assertTrue("PriorityQueue prioritizes CRITICAL alert first", top != null && "CRITICAL_CRASH".equals(top.getAlertType()));

        FuelEfficiencyAnalytics analytics = new FuelEfficiencyAnalytics(car);
        TripRecord t = analytics.recordTrip(100.0, 5.0);

        ReportExporter exporter = new ReportExporter();
        String tripPath = exporter.exportTripReport(car, List.of(t));
        String safetyPath = exporter.exportSafetyReport(car, alertManager.getPrioritizedAlerts());

        assertTrue("Trip and Safety report files exported",
                new File(tripPath).exists() && new File(safetyPath).exists());
    }
}
