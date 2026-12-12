package com.smartcar.drowsiness;

import com.smartcar.common.SafetyFeature;
import com.smartcar.exception.SafetyViolationException;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.EyeStatus;
import com.smartcar.model.SafetyAlert;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;

/**
 * Simulated Driver Drowsiness Detection System.
 * Tracks continuous eye closure duration and triggers alerts only when moving,
 * avoiding duplicate alerts for the same drowsiness incident.
 * Note: Uses simulated eye sensor inputs (not real camera hardware).
 */
public class DriverDrowsinessSystem extends SafetyFeature {
    private final Car car;
    private final AlertManager alertManager;

    public DriverDrowsinessSystem(Car car, AlertManager alertManager) {
        super("Driver Drowsiness Detection System");
        this.car = car;
        this.alertManager = alertManager;
        this.active = true;
    }

    @Override
    public void validateSafetyCondition() throws SafetyViolationException {
        if (this.alertTriggered) {
            throw new SafetyViolationException("Driver drowsiness detected! Please pull over and rest.");
        }
    }

    /**
     * Evaluates current eye status and closure duration.
     * Can be called both by background monitoring thread and manual simulation.
     * Returns true if a new drowsiness alert was triggered on this evaluation.
     */
    public synchronized boolean evaluateDrowsiness(boolean printToConsole) {
        // Stationary car: do not trigger driving drowsiness alerts
        if (!car.isMoving()) {
            return false;
        }

        EyeStatus eyeStatus = car.getEyeStatus();
        int threshold = car.getDrowsinessThresholdSeconds();

        if (eyeStatus == EyeStatus.OPEN) {
            // Reset state when driver becomes alert again
            if (this.alertTriggered) {
                this.alertTriggered = false;
                if (printToConsole) {
                    System.out.println("\n[DROWSINESS MONITOR]: Driver alert (Eyes OPEN). Detection state reset.");
                }
                SystemLogger.log("Driver alert again; drowsiness detection state reset.");
            }
            car.setEyeClosureSeconds(0);
            return false;
        }

        // Eyes are CLOSED while vehicle is moving
        int closedDuration = car.getEyeClosureSeconds();
        if (closedDuration >= threshold) {
            // Prevent duplicate alerts for the same incident
            if (!this.alertTriggered) {
                this.alertTriggered = true;
                String msg = String.format("Driver eyes CLOSED for %d seconds at %.1f km/h!",
                        closedDuration, car.getCurrentSpeed());
                SafetyAlert alert = alertManager.raiseAlert("DROWSINESS_DETECTED", AlertSeverity.CRITICAL, msg);

                if (printToConsole) {
                    printDrowsinessWarning(closedDuration);
                }
                return alert != null;
            }
        }
        return false;
    }

    /**
     * Called by periodic background monitor every 1 second when vehicle is moving.
     */
    public synchronized void tickBackgroundMonitor() {
        if (!car.isMoving()) {
            return;
        }
        if (car.getEyeStatus() == EyeStatus.CLOSED) {
            car.setEyeClosureSeconds(car.getEyeClosureSeconds() + 1);
            evaluateDrowsiness(true);
        } else {
            evaluateDrowsiness(false);
        }
    }

    public void printDrowsinessWarning(int durationSeconds) {
        System.out.println("\n==================================================");
        System.out.println("WARNING: DRIVER DROWSINESS DETECTED!");
        System.out.printf("Vehicle Speed: %.1f km/h%n", car.getCurrentSpeed());
        System.out.println("Eye Status: " + car.getEyeStatus());
        System.out.println("Duration: " + durationSeconds + " seconds");
        System.out.println("Please stop the vehicle safely!");
        System.out.println("(Simulated sensor mode - no physical camera connected)");
        System.out.println("==================================================");
    }

    /**
     * Interactive menu for configuring and simulating driver drowsiness states.
     */
    public void drowsinessMenuInteractive() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- DRIVER DROWSINESS DETECTION (SIMULATED SENSOR) ---");
            System.out.println("Current Eye Status      : " + car.getEyeStatus());
            System.out.println("Continuous Closure Time : " + car.getEyeClosureSeconds() + " seconds");
            System.out.println("Detection Threshold     : " + car.getDrowsinessThresholdSeconds() + " seconds");
            System.out.printf("Vehicle Speed           : %.1f km/h (%s)%n",
                    car.getCurrentSpeed(), car.isMoving() ? "MOVING - Monitoring Active" : "STATIONARY - Driving Alerts Paused");
            System.out.println("Alert Active            : " + (this.alertTriggered ? "YES (Drowsiness Flagged)" : "NO"));

            System.out.println("\n1. Simulate Eyes CLOSED for N Seconds");
            System.out.println("2. Simulate Driver Alert (Eyes OPEN)");
            System.out.println("3. Configure Drowsiness Threshold (seconds)");
            System.out.println("4. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 4);
            switch (choice) {
                case 1:
                    int seconds = InputValidator.readInt("Enter simulated eye closure duration (seconds, 1-30): ", 1, 30);
                    simulateEyesClosed(seconds);
                    break;
                case 2:
                    simulateDriverAlert();
                    break;
                case 3:
                    int threshold = InputValidator.readInt("Enter new drowsiness threshold in seconds (1-15): ", 1, 15);
                    car.setDrowsinessThresholdSeconds(threshold);
                    System.out.println("Drowsiness threshold updated to " + threshold + " seconds.");
                    SystemLogger.log("Drowsiness threshold set to " + threshold + "s.");
                    break;
                case 4:
                    back = true;
                    break;
            }
        }
    }

    public synchronized void simulateEyesClosed(int seconds) {
        car.setEyeStatus(EyeStatus.CLOSED);
        car.setEyeClosureSeconds(seconds);
        if (!car.isMoving()) {
            System.out.println("\n[DROWSINESS MONITOR]: Vehicle is stationary (0 km/h). Driving drowsiness alerts do not trigger while parked.");
            return;
        }
        boolean newlyTriggered = evaluateDrowsiness(true);
        if (!newlyTriggered && this.alertTriggered) {
            System.out.println("\n[DROWSINESS MONITOR]: Alert already active for this incident (duplicate alert suppressed).");
        } else if (!this.alertTriggered) {
            System.out.printf("\n[DROWSINESS MONITOR]: Eyes closed for %ds (below %ds threshold). Stay alert!%n",
                    seconds, car.getDrowsinessThresholdSeconds());
        }
    }

    public synchronized void simulateDriverAlert() {
        car.setEyeStatus(EyeStatus.OPEN);
        evaluateDrowsiness(true);
        if (!car.isMoving()) {
            car.setEyeClosureSeconds(0);
            this.alertTriggered = false;
            System.out.println("\n[DROWSINESS MONITOR]: Driver status set to OPEN (Alert).");
        }
    }
}
