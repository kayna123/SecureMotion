package com.smartcar.maintenance;

import com.smartcar.common.BaseCarSystem;
import com.smartcar.database.MaintenanceDAO;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.Engine;
import com.smartcar.model.MaintenanceRecord;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;
import java.util.ArrayList;
import java.util.List;

/**
 * Rule-based Predictive Maintenance Monitoring module.
 * Monitors engine temperature, engine oil level, battery health, distance travelled,
 * and maintenance intervals without claiming machine-learning prediction.
 */
public class PredictiveMaintenanceSystem extends BaseCarSystem {
    public static final double TEMP_WARNING_THRESHOLD = 105.0;
    public static final double OIL_LOW_THRESHOLD = 25.0;
    public static final double BATTERY_LOW_THRESHOLD = 40.0;
    public static final double SERVICE_INTERVAL_KM = 10000.0;

    private final Car car;
    private final AlertManager alertManager;
    private final MaintenanceDAO maintenanceDAO;
    private final List<MaintenanceRecord> maintenanceHistory;

    public PredictiveMaintenanceSystem(Car car, AlertManager alertManager) {
        super("Predictive Maintenance System");
        this.car = car;
        this.alertManager = alertManager;
        this.maintenanceDAO = new MaintenanceDAO();
        this.maintenanceHistory = new ArrayList<>();
        this.active = true;
    }

    /**
     * Evaluates all rule-based health indicators and returns actionable maintenance alerts.
     */
    public synchronized List<MaintenanceRecord> runHealthDiagnostics(boolean saveRecords) {
        List<MaintenanceRecord> findings = new ArrayList<>();
        Engine engine = car.getEngine();
        double odometer = car.getTotalDistanceKm();
        double sinceService = car.getKilometersSinceLastService();

        // Rule 1: Engine Temperature
        if (engine.getTemperatureCelsius() > TEMP_WARNING_THRESHOLD) {
            MaintenanceRecord rec = new MaintenanceRecord(
                    "Engine Cooling System",
                    "ABNORMAL_TEMP",
                    String.format("Engine temperature is %.1f C (> %.0f C). Check coolant & radiator!",
                            engine.getTemperatureCelsius(), TEMP_WARNING_THRESHOLD),
                    odometer);
            findings.add(rec);
            alertManager.raiseAlert("ENGINE_OVERHEAT", AlertSeverity.CRITICAL, rec.getRecommendation());
        }

        // Rule 2: Engine Oil Level
        if (engine.getOilLevelPercent() < OIL_LOW_THRESHOLD) {
            MaintenanceRecord rec = new MaintenanceRecord(
                    "Engine Oil",
                    "LOW_OIL",
                    String.format("Engine oil level is low (%.1f%%). Top-up or oil change required.",
                            engine.getOilLevelPercent()),
                    odometer);
            findings.add(rec);
            alertManager.raiseAlert("LOW_ENGINE_OIL", AlertSeverity.HIGH, rec.getRecommendation());
        }

        // Rule 3: Battery Health
        if (engine.getBatteryHealthPercent() < BATTERY_LOW_THRESHOLD) {
            MaintenanceRecord rec = new MaintenanceRecord(
                    "12V Battery",
                    "WEAK_BATTERY",
                    String.format("Battery health degraded (%.1f%%). Schedule battery load test.",
                            engine.getBatteryHealthPercent()),
                    odometer);
            findings.add(rec);
            alertManager.raiseAlert("LOW_BATTERY_HEALTH", AlertSeverity.MEDIUM, rec.getRecommendation());
        }

        // Rule 4: Maintenance Interval
        if (sinceService >= SERVICE_INTERVAL_KM) {
            MaintenanceRecord rec = new MaintenanceRecord(
                    "Periodic Vehicle Service",
                    "SERVICE_DUE",
                    String.format("%.1f km driven since last service (interval %.0f km). Full service due!",
                            sinceService, SERVICE_INTERVAL_KM),
                    odometer);
            findings.add(rec);
            alertManager.raiseAlert("SERVICE_REMINDER", AlertSeverity.MEDIUM, rec.getRecommendation());
        } else if (sinceService >= SERVICE_INTERVAL_KM * 0.85) {
            double remaining = SERVICE_INTERVAL_KM - sinceService;
            MaintenanceRecord rec = new MaintenanceRecord(
                    "Upcoming Service",
                    "UPCOMING",
                    String.format("Routine service approaching in %.1f km.", remaining),
                    odometer);
            findings.add(rec);
        }

        if (findings.isEmpty()) {
            findings.add(new MaintenanceRecord(
                    "Overall Vehicle Health",
                    "HEALTHY",
                    "All monitored parameters (Temp, Oil, Battery, Interval) are within normal rules.",
                    odometer));
        }

        if (saveRecords) {
            for (MaintenanceRecord rec : findings) {
                maintenanceHistory.add(rec);
                maintenanceDAO.saveMaintenanceRecord(car.getVin(), rec);
            }
        }
        return findings;
    }

    public void maintenanceMenuInteractive() {
        boolean back = false;
        while (!back) {
            Engine engine = car.getEngine();
            System.out.println("\n--- PREDICTIVE MAINTENANCE (RULE-BASED DIAGNOSTICS) ---");
            System.out.printf("Engine Temperature       : %.1f C (Normal <= %.0f C)%n",
                    engine.getTemperatureCelsius(), TEMP_WARNING_THRESHOLD);
            System.out.printf("Engine Oil Level         : %.1f%% (Min %.0f%%)%n",
                    engine.getOilLevelPercent(), OIL_LOW_THRESHOLD);
            System.out.printf("Battery Health           : %.1f%% (Min %.0f%%)%n",
                    engine.getBatteryHealthPercent(), BATTERY_LOW_THRESHOLD);
            System.out.printf("Total Distance Travelled : %,.1f km%n", car.getTotalDistanceKm());
            System.out.printf("Since Last Service       : %,.1f / %,.0f km%n",
                    car.getKilometersSinceLastService(), SERVICE_INTERVAL_KM);

            System.out.println("\n1. Run Predictive Maintenance Scan & Save");
            System.out.println("2. Simulate Sensor Values (Temp / Oil / Battery / Service Km)");
            System.out.println("3. Complete Maintenance & Reset Service Interval");
            System.out.println("4. View Maintenance History");
            System.out.println("5. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 5);
            switch (choice) {
                case 1:
                    List<MaintenanceRecord> results = runHealthDiagnostics(true);
                    System.out.println("\n--- DIAGNOSTIC RESULTS ---");
                    for (MaintenanceRecord r : results) {
                        System.out.println("  * " + r);
                    }
                    break;
                case 2:
                    simulateMaintenanceSensors();
                    break;
                case 3:
                    completeServiceInteractive();
                    break;
                case 4:
                    displayMaintenanceHistory();
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    private void simulateMaintenanceSensors() {
        double temp = InputValidator.readDouble("Enter Engine Temperature (C) [20 - 150]: ", 20.0, 150.0);
        double oil = InputValidator.readDouble("Enter Engine Oil Level (%) [0 - 100]: ", 0.0, 100.0);
        double battery = InputValidator.readDouble("Enter Battery Health (%) [0 - 100]: ", 0.0, 100.0);
        double serviceKm = InputValidator.readDouble("Enter Distance Since Last Service (km) [0 - 50000]: ", 0.0, 50000.0);

        car.getEngine().setTemperatureCelsius(temp);
        car.getEngine().setOilLevelPercent(oil);
        car.getEngine().setBatteryHealthPercent(battery);
        car.setKilometersSinceLastService(serviceKm);

        List<MaintenanceRecord> results = runHealthDiagnostics(true);
        System.out.println("\n--- UPDATED HEALTH EVALUATION ---");
        for (MaintenanceRecord r : results) {
            System.out.println("  * " + r);
        }
    }

    private void completeServiceInteractive() {
        car.setKilometersSinceLastService(0.0);
        car.getEngine().setOilLevelPercent(100.0);
        car.getEngine().setBatteryHealthPercent(98.0);
        if (car.getEngine().getTemperatureCelsius() > TEMP_WARNING_THRESHOLD) {
            car.getEngine().setTemperatureCelsius(90.0);
        }
        MaintenanceRecord record = new MaintenanceRecord(
                "Full Service Completed",
                "COMPLETED",
                "Oil changed, battery checked, cooling inspected, interval reset to 0 km.",
                car.getTotalDistanceKm());
        synchronized (this) {
            maintenanceHistory.add(record);
        }
        maintenanceDAO.saveMaintenanceRecord(car.getVin(), record);
        System.out.println("\n[MAINTENANCE]: Service completed and interval reset to 0.0 km.");
        SystemLogger.log("Routine maintenance completed and recorded.");
    }

    public void displayMaintenanceHistory() {
        List<MaintenanceRecord> list = maintenanceDAO.getMaintenanceHistory(car.getVin());
        if (list.isEmpty()) {
            synchronized (this) {
                list = new ArrayList<>(maintenanceHistory);
            }
        }
        System.out.println("\n--- MAINTENANCE HISTORY ---");
        if (list.isEmpty()) {
            System.out.println("No maintenance records logged yet.");
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            System.out.println((i + 1) + ". " + list.get(i));
        }
    }

    public synchronized List<MaintenanceRecord> getInMemoryHistory() {
        return new ArrayList<>(maintenanceHistory);
    }
}
