package com.smartcar.safety;

import com.smartcar.common.SafetyFeature;
import com.smartcar.exception.SafetyViolationException;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;

/**
 * Enhanced Overspeeding Detection System.
 * Continuously monitors speed against configurable limits, tracks repeated violations,
 * saves violations to MySQL via AlertManager, and resets violation state once speed is safe.
 */
public class SpeedLimitSystem extends SafetyFeature {
    private final Car car;
    private final AlertManager alertManager;

    public SpeedLimitSystem(Car car) {
        this(car, null);
    }

    public SpeedLimitSystem(Car car, AlertManager alertManager) {
        super("Speed Limit Alert System");
        this.car = car;
        this.alertManager = alertManager;
        this.active = true;
    }

    @Override
    public void validateSafetyCondition() throws SafetyViolationException {
        if (car.getCurrentSpeed() > car.getSpeedLimit()) {
            this.alertTriggered = true;
            throw new SafetyViolationException(String.format(
                    "OVERSPEED VIOLATION! Speed %.1f km/h exceeds maximum configured limit of %.1f km/h!",
                    car.getCurrentSpeed(), car.getSpeedLimit()));
        }
        this.alertTriggered = false;
    }

    public void speedLimitMenuInteractive() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- SPEED LIMIT VIOLATION MONITORING ---");
            System.out.printf("Current Speed       : %.1f km/h%n", car.getCurrentSpeed());
            System.out.printf("Configured Limit    : %.1f km/h%n", car.getSpeedLimit());
            System.out.println("Violation Active    : " + (car.isSpeedViolationActive() ? "YES (OVERSPEEDING)" : "NO (SAFE)"));
            System.out.println("Repeated Violations : " + car.getSpeedViolationCount());

            System.out.println("\n1. Simulate / Update Vehicle Speed");
            System.out.println("2. Configure Speed Limit Threshold");
            System.out.println("3. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 3);
            switch (choice) {
                case 1:
                    double speed = InputValidator.readDouble("Enter vehicle speed in km/h (0 - 250): ", 0.0, 250.0);
                    car.setCurrentSpeed(speed);
                    checkSpeedThreshold();
                    break;
                case 2:
                    double newLimit = InputValidator.readDouble("Enter new speed limit in km/h (30.0 to 180.0): ", 30.0, 180.0);
                    car.setSpeedLimit(newLimit);
                    System.out.printf("Speed limit updated to: %.1f km/h%n", newLimit);
                    SystemLogger.log("Speed limit reconfigured to " + newLimit + " km/h.");
                    checkSpeedThreshold();
                    break;
                case 3:
                    back = true;
                    break;
            }
        }
    }

    /**
     * Checks speed against limit, tracks unique violation incidents,
     * and resets violation state when speed returns to safe range.
     */
    public synchronized boolean checkSpeedThreshold() {
        return evaluateSpeed(true);
    }

    public synchronized boolean evaluateSpeed(boolean printStatus) {
        double current = car.getCurrentSpeed();
        double limit = car.getSpeedLimit();

        if (current > limit) {
            this.alertTriggered = true;
            double excess = current - limit;

            if (!car.isSpeedViolationActive()) {
                car.setSpeedViolationActive(true);
                car.incrementSpeedViolationCount();
                String msg = String.format("Speed limit violated! %.1f km/h exceeds %.1f km/h limit (Violation #%d)",
                        current, limit, car.getSpeedViolationCount());

                if (alertManager != null) {
                    alertManager.raiseAlert("SPEED_VIOLATION", AlertSeverity.HIGH, msg);
                } else {
                    SystemLogger.logAlert(msg);
                }

                if (printStatus) {
                    System.out.println("\n[!] OVERSPEED WARNING: Slow down immediately!");
                    System.out.printf("Vehicle is traveling at %.1f km/h (%.1f km/h over %.1f km/h limit). Violation #%d logged.%n",
                            current, excess, limit, car.getSpeedViolationCount());
                }
                return true;
            } else if (printStatus) {
                System.out.printf("\n[!] OVERSPEED ACTIVE: Still above %.1f km/h limit (Current: %.1f km/h).%n",
                        limit, current);
            }
        } else {
            this.alertTriggered = false;
            if (car.isSpeedViolationActive()) {
                car.setSpeedViolationActive(false);
                SystemLogger.log("Speed returned to safe range (" + current + " km/h). Violation state reset.");
                if (printStatus) {
                    System.out.printf("Speed returned to SAFE range (%.1f km/h). Violation state reset.%n", current);
                }
            } else if (printStatus) {
                System.out.printf("Speed Status: SAFE (%.1f km/h within limit of %.1f km/h)%n", current, limit);
            }
        }
        return false;
    }
}
