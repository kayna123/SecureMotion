package com.smartcar.maintenance;

import com.smartcar.common.BaseCarSystem;
import com.smartcar.database.VehicleDAO;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.Tyre;
import com.smartcar.model.TyreStatus;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;

/**
 * Enhanced Tyre Pressure Monitoring System (TPMS).
 * Supports configurable normal/low/critical PSI thresholds, duplicate-alert suppression,
 * 2D axle display, and MySQL persistence.
 * Note: Uses simulated sensor values (not physical TPMS RF hardware).
 */
public class TyrePressureMonitoringSystem extends BaseCarSystem {
    private final Car car;
    private final AlertManager alertManager;
    private final VehicleDAO vehicleDAO;
    private final TyreStatus[] lastAlertedStatus;

    public TyrePressureMonitoringSystem(Car car) {
        this(car, null);
    }

    public TyrePressureMonitoringSystem(Car car, AlertManager alertManager) {
        super("Tyre Pressure Monitoring System (TPMS)");
        this.car = car;
        this.alertManager = alertManager;
        this.vehicleDAO = new VehicleDAO();
        this.lastAlertedStatus = new TyreStatus[] {
            TyreStatus.NORMAL, TyreStatus.NORMAL, TyreStatus.NORMAL, TyreStatus.NORMAL
        };
        this.active = true;
    }

    public void checkTyrePressureInteractive() {
        boolean back = false;
        while (!back) {
            Tyre sample = car.getTyres()[0];
            System.out.println("\n--- TYRE PRESSURE MONITORING SYSTEM (SIMULATED SENSORS) ---");
            System.out.printf("Thresholds -> Critical: < %.1f PSI | Low: %.1f - %.1f PSI | Normal: %.1f - %.1f PSI | High: > %.1f PSI%n",
                    sample.getCriticalLowThreshold(),
                    sample.getCriticalLowThreshold(), sample.getMinNormalThreshold() - 0.1,
                    sample.getMinNormalThreshold(), sample.getMaxNormalThreshold(),
                    sample.getMaxNormalThreshold());

            System.out.println("\n1. View Current 4-Tyre Pressure Status");
            System.out.println("2. Enter / Simulate Pressures for All 4 Tyres");
            System.out.println("3. Update Individual Tyre Pressure");
            System.out.println("4. Configure Pressure Threshold Ranges");
            System.out.println("5. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 5);
            switch (choice) {
                case 1:
                    displayTyreMatrix();
                    evaluateTyreAlerts(true, false);
                    break;
                case 2:
                    inputAllTyrePressures();
                    displayTyreMatrix();
                    evaluateTyreAlerts(true, true);
                    break;
                case 3:
                    updateSingleTyreInteractive();
                    break;
                case 4:
                    configureThresholdsInteractive();
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    private void inputAllTyrePressures() {
        Tyre[] tyres = car.getTyres();
        System.out.println("\nEnter simulated tyre pressures for all four tyres:");
        for (Tyre tyre : tyres) {
            double psi = InputValidator.readDouble("Enter " + tyre.getPosition() + " Tyre Pressure (PSI) [5 to 60]: ", 5.0, 60.0);
            tyre.setCurrentPressurePsi(psi);
        }
        SystemLogger.log("Tyre pressures updated via TPMS simulator.");
    }

    private void updateSingleTyreInteractive() {
        Tyre[] tyres = car.getTyres();
        for (int i = 0; i < tyres.length; i++) {
            System.out.printf("%d. %s (Current: %.1f PSI)%n", i + 1, tyres[i].getPosition(), tyres[i].getCurrentPressurePsi());
        }
        int idx = InputValidator.readInt("Select Tyre (1-4): ", 1, 4) - 1;
        double psi = InputValidator.readDouble("Enter new pressure (PSI) [5 to 60]: ", 5.0, 60.0);
        tyres[idx].setCurrentPressurePsi(psi);
        displayTyreMatrix();
        evaluateTyreAlerts(true, true);
    }

    private void configureThresholdsInteractive() {
        double crit = InputValidator.readDouble("Enter Critical Low PSI threshold (e.g. 22.0): ", 10.0, 28.0);
        double minNorm = InputValidator.readDouble("Enter Minimum Normal PSI threshold (e.g. 30.0): ", crit + 1.0, 34.0);
        double maxNorm = InputValidator.readDouble("Enter Maximum Normal PSI threshold (e.g. 35.0): ", minNorm + 1.0, 45.0);
        configureAllThresholds(crit, minNorm, maxNorm);
        System.out.println("TPMS thresholds updated successfully for all 4 tyres.");
    }

    public synchronized void configureAllThresholds(double criticalLow, double minNormal, double maxNormal) {
        for (Tyre t : car.getTyres()) {
            t.configureThresholds(criticalLow, minNormal, maxNormal);
        }
    }

    /**
     * Evaluates all 4 tyres, raises non-duplicate alerts, and saves abnormal events to MySQL.
     */
    public synchronized void evaluateTyreAlerts(boolean printToConsole, boolean saveLogs) {
        Tyre[] tyres = car.getTyres();
        for (int i = 0; i < tyres.length; i++) {
            Tyre t = tyres[i];
            TyreStatus currentStatus = t.getTyreStatus();

            if (currentStatus == TyreStatus.NORMAL) {
                if (lastAlertedStatus[i] != TyreStatus.NORMAL) {
                    lastAlertedStatus[i] = TyreStatus.NORMAL;
                    SystemLogger.log(t.getPosition() + " tyre pressure returned to NORMAL (" + t.getCurrentPressurePsi() + " PSI).");
                }
                continue;
            }

            if (printToConsole) {
                System.out.printf("WARNING: %s detected in %s Tyre (%.1f PSI)!%n",
                        currentStatus.name(), t.getPosition(), t.getCurrentPressurePsi());
            }

            // Avoid duplicate alerts for the same tyre state until status changes
            if (lastAlertedStatus[i] != currentStatus) {
                lastAlertedStatus[i] = currentStatus;
                AlertSeverity severity = (currentStatus == TyreStatus.CRITICAL) ? AlertSeverity.CRITICAL : AlertSeverity.HIGH;
                String msg = String.format("%s tyre %s pressure: %.1f PSI",
                        t.getPosition(), currentStatus.name(), t.getCurrentPressurePsi());
                if (alertManager != null) {
                    alertManager.raiseAlert("TYRE_PRESSURE_" + currentStatus.name(), severity, msg);
                } else {
                    SystemLogger.logWarning(msg);
                }
                if (saveLogs) {
                    vehicleDAO.saveTyrePressureLog(car.getVin(), t);
                }
            }
        }
    }

    public void displayTyreMatrix() {
        Tyre[] tyres = car.getTyres();
        Tyre[][] tyreLayout = new Tyre[][] {
            { tyres[0], tyres[1] },
            { tyres[2], tyres[3] }
        };

        System.out.println("\n================ TYRE PRESSURE MONITORING ================");
        for (int row = 0; row < tyreLayout.length; row++) {
            String axle = (row == 0) ? "FRONT AXLE" : "REAR AXLE ";
            System.out.println(" [" + axle + "]");
            for (int col = 0; col < tyreLayout[row].length; col++) {
                Tyre t = tyreLayout[row][col];
                System.out.printf("   %-12s : %5.1f PSI - %s%n",
                        t.getPosition(),
                        t.getCurrentPressurePsi(),
                        t.getTyreStatus().name());
            }
        }
        System.out.println("==========================================================");
    }
}
