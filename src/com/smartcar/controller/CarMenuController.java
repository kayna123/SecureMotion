package com.smartcar.controller;

import com.smartcar.analytics.FuelEfficiencyAnalytics;
import com.smartcar.comfort.*;
import com.smartcar.dashboard.DashboardDisplay;
import com.smartcar.database.DBConnection;
import com.smartcar.database.VehicleDAO;
import com.smartcar.drowsiness.DriverDrowsinessSystem;
import com.smartcar.emergency.EmergencySOSSystem;
import com.smartcar.engine.*;
import com.smartcar.exception.CarException;
import com.smartcar.logging.AppLogger;
import com.smartcar.maintenance.*;
import com.smartcar.model.Car;
import com.smartcar.model.SafetyAlert;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.monitoring.VehicleMonitorManager;
import com.smartcar.report.ReportExporter;
import com.smartcar.safety.*;
import com.smartcar.security.*;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;
import java.io.IOException;
import java.util.List;

/**
 * Main controller integrating all original vehicle features (1-23)
 * and all advanced safety, analytics, database, and monitoring modules (24-32).
 */
public class CarMenuController {
    private final Car car;

    // Advanced safety, monitoring, analytics, database & reporting modules
    private final AlertManager alertManager;
    private final DriverDrowsinessSystem drowsinessSystem;
    private final TyrePressureMonitoringSystem tyrePressureMonitoringSystem;
    private final SpeedLimitSystem speedLimitSystem;
    private final VehicleMonitorManager monitorManager;
    private final FuelEfficiencyAnalytics fuelEfficiencyAnalytics;
    private final EmergencySOSSystem emergencySOSSystem;
    private final PredictiveMaintenanceSystem predictiveMaintenanceSystem;
    private final ReportExporter reportExporter;
    private final VehicleDAO vehicleDAO;

    // Existing car operation subsystems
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

    public CarMenuController(Car car) {
        this.car = car;

        // Shared alert and monitoring pipeline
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
        this.vehicleDAO = new VehicleDAO();

        // Existing subsystems wired to shared Car & monitoring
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
    }

    /**
     * Starts the unified interactive menu loop showing all existing (1-23)
     * and advanced add-on (24-32) features directly.
     */
    public void startMenuLoop() {
        boolean running = true;
        while (running) {
            displayMainMenu();
            int choice = InputValidator.readInt("Enter Your Choice (0-32): ", 0, 32);

            try {
                switch (choice) {
                    case 1:  engineControlSystem.startEngine(); break;
                    case 2:  engineControlSystem.stopEngine(); break;
                    case 3:  seatbeltSystem.seatbeltMenuInteractive(); break;
                    case 4:  gearShiftSystem.changeGearInteractive(); break;
                    case 5:  headlightControlSystem.headlightMenuInteractive(); break;
                    case 6:  mirrorControlSystem.mirrorMenuInteractive(); break;
                    case 7:  doorLockSystem.doorLockMenuInteractive(); break;
                    case 8:  fuelMonitoringSystem.monitorFuelInteractive(); break;
                    case 9:  childLockSystem.childLockMenuInteractive(); break;
                    case 10: airbagSystem.displayAirbagStatusInteractive(); break;
                    case 11: parkingSensorSystem.parkAssistInteractive(); break;
                    case 12: climateControlSystem.acMenuInteractive(); break;
                    case 13: climateControlSystem.heaterMenuInteractive(); break;
                    case 14: hornSystem.honkHorn(); break;
                    case 15: collisionDetectionSystem.simulateCollisionInteractive(); break;
                    case 16: speedLimitSystem.speedLimitMenuInteractive(); break;
                    case 17: tyrePressureMonitoringSystem.checkTyrePressureInteractive(); break;
                    case 18: serviceReminderSystem.serviceReminderInteractive(); break;
                    case 19: trunkControlSystem.trunkMenuInteractive(); break;
                    case 20: wiperControlSystem.frontWiperMenuInteractive(); break;
                    case 21: wiperControlSystem.rearWiperMenuInteractive(); break;
                    case 22: rearCameraSystem.activateRearCameraInteractive(); break;
                    case 23: dashboardDisplay.displayStatus(); break;
                    case 24: speedControlSystem.adjustSpeedInteractive(); break;
                    case 25: drowsinessSystem.drowsinessMenuInteractive(); break;
                    case 26: fuelEfficiencyAnalytics.analyticsMenuInteractive(); break;
                    case 27: emergencySOSSystem.sosMenuInteractive(); break;
                    case 28: predictiveMaintenanceSystem.maintenanceMenuInteractive(); break;
                    case 29: fuelEfficiencyAnalytics.displayTripHistory(); break;
                    case 30: displaySafetyAlertHistory(); break;
                    case 31: exportReportsMenu(); break;
                    case 32: databaseInfoMenu(); break;
                    case 0:
                        shutdownSystem();
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid selection! Please choose an option from the menu.");
                }
            } catch (CarException e) {
                System.out.println("\n[SYSTEM ALERT / EXCEPTION] " + e.getMessage());
                SystemLogger.logAlert(e.getMessage());
            } catch (Exception e) {
                System.out.println("\n[UNEXPECTED ERROR] An unexpected error occurred: " + e.getMessage());
                AppLogger.error("Unexpected controller error: " + e.getMessage());
            }

            if (running && choice != 23) {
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
        System.out.println("1.  Start Engine");
        System.out.println("2.  Stop Engine");
        System.out.println("3.  Seatbelt Detection");
        System.out.println("4.  Change Gear");
        System.out.println("5.  Headlight Control");
        System.out.println("6.  Side Mirror Control");
        System.out.println("7.  Door Lock / Unlock");
        System.out.println("8.  Fuel Monitoring");
        System.out.println("9.  Child Lock");
        System.out.println("10. Airbag System");
        System.out.println("11. Parking Sensor");
        System.out.println("12. AC Control");
        System.out.println("13. Heater Control");
        System.out.println("14. Horn");
        System.out.println("15. Collision Detection");
        System.out.println("16. Speed Limit / Violation Monitoring");
        System.out.println("17. Tyre Pressure Monitoring (TPMS)");
        System.out.println("18. Service Reminder");
        System.out.println("19. Trunk Control");
        System.out.println("20. Front Wiper");
        System.out.println("21. Rear Wiper");
        System.out.println("22. Rear Camera Detection");
        System.out.println("23. View Car Status (Dashboard)");
        System.out.println("----------- ADVANCED ADD-ON MODULES -----------");
        System.out.println("24. Speed & Braking Control");
        System.out.println("25. Driver Drowsiness Detection");
        System.out.println("26. Fuel Efficiency Analytics");
        System.out.println("27. Emergency SOS");
        System.out.println("28. Predictive Maintenance");
        System.out.println("29. Trip History");
        System.out.println("30. Safety Alert History");
        System.out.println("31. Export Reports");
        System.out.println("32. Database Information");
        System.out.println("0.  Exit");
        System.out.println("-------------------------------------------------");
    }

    private void displaySafetyAlertHistory() {
        System.out.println("\n--- SAFETY ALERT HISTORY ---");
        System.out.println("1. Chronological Alert History (MySQL / Session)");
        System.out.println("2. Prioritized Critical Alerts (PriorityQueue Order)");

        int option = InputValidator.readInt("Select View (1-2): ", 1, 2);
        List<SafetyAlert> alerts = (option == 2)
                ? alertManager.getPrioritizedAlerts()
                : alertManager.getCombinedAlertHistory();

        if (alerts.isEmpty()) {
            System.out.println("No safety alerts recorded yet.");
            return;
        }
        for (int i = 0; i < alerts.size(); i++) {
            System.out.println((i + 1) + ". " + alerts.get(i));
        }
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
            System.out.println("DB Car Record      : " + vehicleDAO.getCarDatabaseSummary(car.getVin()));
            if (InputValidator.readBoolean("\nSync Car & Driver details to MySQL using JDBC Transaction?")) {
                try {
                    vehicleDAO.saveCarAndDriverTransaction(car);
                    System.out.println("Car and Driver details synced successfully via JDBC transaction.");
                } catch (CarException e) {
                    System.out.println("[DB ERROR] " + e.getMessage());
                }
            }
        } else {
            System.out.println("\n[NOTE]: To enable live MySQL persistence, start MySQL Server, run sql/schema.sql,");
            System.out.println("        and include mysql-connector-j JAR in your classpath.");
        }
    }

    /**
     * Gracefully closes monitoring threads and flushes remaining alerts on exit.
     */
    public void shutdownSystem() {
        fuelEfficiencyAnalytics.completeActiveDrivingTrip();
        monitorManager.stopMonitoring();
        alertManager.flushPendingAlertsToDatabase();
        System.out.println("\nAll background tasks closed cleanly. Exiting Smart Car Safety System. Drive safely!");
    }

    // Accessors useful for automated tests and diagnostics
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
