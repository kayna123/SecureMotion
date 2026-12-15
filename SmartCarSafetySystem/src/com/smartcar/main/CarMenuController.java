package com.smartcar.main;

import com.smartcar.database.CarDAO;
import com.smartcar.database.DBConnection;
import com.smartcar.features.*;
import com.smartcar.model.Car;
import com.smartcar.model.SafetyAlert;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.monitoring.VehicleMonitorManager;
import com.smartcar.util.AppLogger;
import com.smartcar.util.CarException;
import com.smartcar.util.InputValidator;
import com.smartcar.util.ReportExporter;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main menu controller integrating all 32 Smart Car features using
 * clean lambda-based menu dispatch.
 */
public class CarMenuController {
    @FunctionalInterface
    private interface MenuAction {
        void execute() throws CarException;
    }

    private final Car car;
    private final AlertManager alertManager;
    private final DriverDrowsinessSystem drowsinessSystem;
    private final TyrePressureMonitoringSystem tyrePressureMonitoringSystem;
    private final SpeedLimitSystem speedLimitSystem;
    private final VehicleMonitorManager monitorManager;
    private final FuelEfficiencyAnalytics fuelEfficiencyAnalytics;
    private final EmergencySOSSystem emergencySOSSystem;
    private final PredictiveMaintenanceSystem predictiveMaintenanceSystem;
    private final ReportExporter reportExporter;
    private final CarDAO carDAO;

    private final EngineControlSystem engineControlSystem;
    private final FuelMonitoringSystem fuelMonitoringSystem;
    private final GearShiftSystem gearShiftSystem;
    private final SpeedControlSystem speedControlSystem;
    private final SeatbeltSystem seatbeltSystem;
    private final AirbagSystem airbagSystem;
    private final CollisionDetectionSystem collisionDetectionSystem;
    private final ParkingSensorSystem parkingSensorSystem;
    private final RearCameraSystem rearCameraSystem;
    private final ChildLockSystem childLockSystem;
    private final HeadlightControlSystem headlightControlSystem;
    private final MirrorControlSystem mirrorControlSystem;
    private final ClimateControlSystem climateControlSystem;
    private final HornSystem hornSystem;
    private final TrunkControlSystem trunkControlSystem;
    private final WiperControlSystem wiperControlSystem;
    private final DoorLockSystem doorLockSystem;
    private final ServiceReminderSystem serviceReminderSystem;
    private final DashboardDisplay dashboardDisplay;

    private final Map<Integer, MenuAction> menuActions = new HashMap<>();

    public CarMenuController(Car car) {
        this.car = car;

        this.alertManager = new AlertManager(car);
        this.drowsinessSystem = new DriverDrowsinessSystem(car, alertManager);
        this.tyrePressureMonitoringSystem = new TyrePressureMonitoringSystem(car, alertManager);
        this.speedLimitSystem = new SpeedLimitSystem(car, alertManager);
        this.monitorManager = new VehicleMonitorManager(
                car, alertManager, drowsinessSystem, tyrePressureMonitoringSystem, speedLimitSystem);

        this.fuelEfficiencyAnalytics = new FuelEfficiencyAnalytics(car);
        this.emergencySOSSystem = new EmergencySOSSystem(car, alertManager);
        this.predictiveMaintenanceSystem = new PredictiveMaintenanceSystem(car, alertManager);
        this.reportExporter = new ReportExporter();
        this.carDAO = new CarDAO();

        this.engineControlSystem = new EngineControlSystem(car, monitorManager);
        this.fuelMonitoringSystem = new FuelMonitoringSystem(car);
        this.gearShiftSystem = new GearShiftSystem(car);
        this.speedControlSystem = new SpeedControlSystem(car);
        this.seatbeltSystem = new SeatbeltSystem(car);
        this.airbagSystem = new AirbagSystem(car);
        this.collisionDetectionSystem = new CollisionDetectionSystem(car, airbagSystem);
        this.collisionDetectionSystem.setAlertAndMonitorManagers(alertManager, monitorManager);
        this.parkingSensorSystem = new ParkingSensorSystem();
        this.rearCameraSystem = new RearCameraSystem(car);
        this.childLockSystem = new ChildLockSystem(car);
        this.headlightControlSystem = new HeadlightControlSystem(car);
        this.mirrorControlSystem = new MirrorControlSystem(car);
        this.climateControlSystem = new ClimateControlSystem(car);
        this.hornSystem = new HornSystem();
        this.trunkControlSystem = new TrunkControlSystem(car);
        this.wiperControlSystem = new WiperControlSystem(car);
        this.doorLockSystem = new DoorLockSystem(car);
        this.serviceReminderSystem = new ServiceReminderSystem(car);
        this.dashboardDisplay = new DashboardDisplay(car);

        registerMenuActions();
    }

    private void registerMenuActions() {
        menuActions.put(1, () -> engineControlSystem.startEngine());
        menuActions.put(2, () -> engineControlSystem.stopEngine());
        menuActions.put(3, () -> seatbeltSystem.seatbeltMenuInteractive());
        menuActions.put(4, () -> gearShiftSystem.changeGearInteractive());
        menuActions.put(5, () -> headlightControlSystem.headlightMenuInteractive());
        menuActions.put(6, () -> mirrorControlSystem.mirrorMenuInteractive());
        menuActions.put(7, () -> doorLockSystem.doorLockMenuInteractive());
        menuActions.put(8, () -> fuelMonitoringSystem.monitorFuelInteractive());
        menuActions.put(9, () -> childLockSystem.childLockMenuInteractive());
        menuActions.put(10, () -> airbagSystem.displayAirbagStatusInteractive());
        menuActions.put(11, () -> parkingSensorSystem.parkAssistInteractive());
        menuActions.put(12, () -> climateControlSystem.acMenuInteractive());
        menuActions.put(13, () -> climateControlSystem.heaterMenuInteractive());
        menuActions.put(14, () -> hornSystem.honkHorn());
        menuActions.put(15, () -> collisionDetectionSystem.simulateCollisionInteractive());
        menuActions.put(16, () -> speedLimitSystem.speedLimitMenuInteractive());
        menuActions.put(17, () -> tyrePressureMonitoringSystem.checkTyrePressureInteractive());
        menuActions.put(18, () -> serviceReminderSystem.serviceReminderInteractive());
        menuActions.put(19, () -> trunkControlSystem.trunkMenuInteractive());
        menuActions.put(20, () -> wiperControlSystem.frontWiperMenuInteractive());
        menuActions.put(21, () -> wiperControlSystem.rearWiperMenuInteractive());
        menuActions.put(22, () -> rearCameraSystem.activateRearCameraInteractive());
        menuActions.put(23, () -> dashboardDisplay.displayStatus());
        menuActions.put(24, () -> speedControlSystem.adjustSpeedInteractive());
        menuActions.put(25, () -> drowsinessSystem.drowsinessMenuInteractive());
        menuActions.put(26, () -> fuelEfficiencyAnalytics.analyticsMenuInteractive());
        menuActions.put(27, () -> emergencySOSSystem.sosMenuInteractive());
        menuActions.put(28, () -> predictiveMaintenanceSystem.maintenanceMenuInteractive());
        menuActions.put(29, () -> fuelEfficiencyAnalytics.displayTripHistory());
        menuActions.put(30, () -> displaySafetyAlertHistory());
        menuActions.put(31, () -> exportReportsMenu());
        menuActions.put(32, () -> databaseInfoMenu());
    }

    public void startMenuLoop() {
        boolean running = true;
        while (running) {
            displayMainMenu();
            int choice = InputValidator.readInt("Enter Your Choice (0-32): ", 0, 32);

            if (choice == 0) {
                shutdownSystem();
                running = false;
                continue;
            }

            try {
                MenuAction action = menuActions.get(choice);
                if (action != null) {
                    action.execute();
                } else {
                    System.out.println("Invalid selection! Please choose an option from the menu.");
                }
            } catch (CarException e) {
                System.out.println("\n[SYSTEM ALERT / EXCEPTION] " + e.getMessage());
                AppLogger.logAlert(e.getMessage());
            } catch (Exception e) {
                System.out.println("\n[UNEXPECTED ERROR] An unexpected error occurred: " + e.getMessage());
                AppLogger.error("Unexpected controller error: " + e.getMessage());
            }

            if (choice != 23) {
                InputValidator.pressEnterToContinue();
            }
        }
    }

    private void displayMainMenu() {
        String monitorState = monitorManager.isMonitoringActive() ? "ACTIVE" : "STANDBY";
        System.out.println("\n================ SMART CAR SAFETY SYSTEM ================");
        System.out.printf(" Engine: %-7s | Gear: %-11s | Speed: %.1f km/h | Monitor: %s%n",
                car.getEngine().isRunning() ? "ON" : "OFF",
                car.getCurrentGear(),
                car.getCurrentSpeed(),
                monitorState);
        System.out.println("----------- STANDARD CAR FEATURES -----------");
        System.out.println("1.  Start Engine                 13. Heater Control");
        System.out.println("2.  Stop Engine                  14. Horn");
        System.out.println("3.  Seatbelt Detection           15. Collision Detection");
        System.out.println("4.  Change Gear                  16. Speed Limit Monitoring");
        System.out.println("5.  Headlight Control            17. Tyre Pressure (TPMS)");
        System.out.println("6.  Side Mirror Control          18. Service Reminder");
        System.out.println("7.  Door Lock / Unlock           19. Trunk Control");
        System.out.println("8.  Fuel Monitoring              20. Front Wiper");
        System.out.println("9.  Child Lock                   21. Rear Wiper");
        System.out.println("10. Airbag System                22. Rear Camera Detection");
        System.out.println("11. Parking Sensor               23. View Dashboard Status");
        System.out.println("12. AC Control");
        System.out.println("----------- ADVANCED ADD-ON MODULES -----------");
        System.out.println("24. Speed & Braking Control      29. Trip History");
        System.out.println("25. Driver Drowsiness Detection  30. Safety Alert History");
        System.out.println("26. Fuel Efficiency Analytics    31. Export Reports");
        System.out.println("27. Emergency SOS                32. Database Information");
        System.out.println("28. Predictive Maintenance        0. Exit");
        System.out.println("---------------------------------------------------------");
    }

    private void displaySafetyAlertHistory() {
        System.out.println("\n--- SAFETY ALERT HISTORY ---");
        System.out.println("1. Chronological Alert History (MySQL / Session)");
        System.out.println("2. Prioritized Critical Alerts (Sorted by Severity)");

        int option = InputValidator.readInt("Select View (1-2): ", 1, 2);
        List<SafetyAlert> alerts = (option == 2)
                ? alertManager.getPrioritizedAlerts()
                : alertManager.getCombinedAlertHistory();

        if (alerts.isEmpty()) {
            System.out.println("No safety alerts recorded yet.");
            return;
        }
        alerts.forEach(alert -> System.out.println("  * " + alert));
        System.out.println("\nPending DB Queue Size: " + alertManager.getPendingQueueSize());
    }

    private void exportReportsMenu() {
        System.out.println("\n--- EXPORT REPORTS (FILE HANDLING) ---");
        System.out.println("1. Export Trip & Fuel Efficiency Report");
        System.out.println("2. Export Safety Alert Report");
        System.out.println("3. Export Both Reports");
        System.out.println("4. Cancel");

        int choice = InputValidator.readInt("Enter Choice: ", 1, 4);
        try {
            if (choice == 1 || choice == 3) {
                String path = reportExporter.exportTripReport(car, fuelEfficiencyAnalytics.getCombinedTripHistory());
                System.out.println("Trip report saved to: " + path);
            }
            if (choice == 2 || choice == 3) {
                String path = reportExporter.exportSafetyReport(car, alertManager.getPrioritizedAlerts());
                System.out.println("Safety report saved to: " + path);
            }
        } catch (IOException e) {
            System.out.println("[FILE ERROR] Could not export report: " + e.getMessage());
            AppLogger.error("Report export failed: " + e.getMessage());
        }
    }

    private void databaseInfoMenu() {
        System.out.println("\n--- MYSQL DATABASE & LOGGING DIAGNOSTICS ---");
        boolean connected = DBConnection.testConnection();
        System.out.println("JDBC URL           : " + DBConnection.getUrl());
        System.out.println("Configured User    : " + DBConnection.getUser());
        System.out.println("Connection Status  : " + (connected ? "CONNECTED" : "OFFLINE (Memory Fallback Active)"));
        System.out.println("Details            : " + DBConnection.getLastStatusMessage());
        System.out.println("Pending Alert Queue: " + alertManager.getPendingQueueSize());
        System.out.println("Monitor Threads    : " + (monitorManager.isMonitoringActive() ? "RUNNING" : "STOPPED")
                + " (Cycles: " + monitorManager.getMonitorCycles() + ")");
        System.out.println("App Log File       : " + AppLogger.getLogFilePath());

        if (connected) {
            System.out.println("DB Car Record      : " + carDAO.getCarDatabaseSummary(car.getVin()));
            if (InputValidator.readBoolean("\nSync Car & Driver details to MySQL using JDBC Transaction?")) {
                if (carDAO.saveCarAndDriverTransaction(car)) {
                    System.out.println("Car and Driver details synced successfully via JDBC transaction.");
                } else {
                    System.out.println("[DB ERROR] Could not sync Car and Driver details.");
                }
            }
        } else {
            System.out.println("\n[NOTE]: To enable live MySQL persistence, start MySQL Server, run sql/schema.sql,");
            System.out.println("        and include mysql-connector-j JAR in your classpath.");
        }
    }

    public void shutdownSystem() {
        fuelEfficiencyAnalytics.completeActiveDrivingTrip();
        monitorManager.stopMonitoring();
        alertManager.flushPendingAlertsToDatabase();
        System.out.println("\nAll background tasks closed cleanly. Exiting Smart Car Safety System. Drive safely!");
    }

    public AlertManager getAlertManager() { return alertManager; }
    public DriverDrowsinessSystem getDrowsinessSystem() { return drowsinessSystem; }
    public TyrePressureMonitoringSystem getTyrePressureMonitoringSystem() { return tyrePressureMonitoringSystem; }
    public SpeedLimitSystem getSpeedLimitSystem() { return speedLimitSystem; }
    public VehicleMonitorManager getMonitorManager() { return monitorManager; }
    public FuelEfficiencyAnalytics getFuelEfficiencyAnalytics() { return fuelEfficiencyAnalytics; }
    public EmergencySOSSystem getEmergencySOSSystem() { return emergencySOSSystem; }
    public PredictiveMaintenanceSystem getPredictiveMaintenanceSystem() { return predictiveMaintenanceSystem; }
    public EngineControlSystem getEngineControlSystem() { return engineControlSystem; }
}
