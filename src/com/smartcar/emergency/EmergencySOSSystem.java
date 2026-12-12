package com.smartcar.emergency;

import com.smartcar.common.SafetyFeature;
import com.smartcar.exception.SafetyViolationException;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.EmergencyContact;
import com.smartcar.model.SafetyAlert;
import com.smartcar.monitoring.AlertManager;
import com.smartcar.util.InputValidator;
import com.smartcar.util.StringFormatter;
import com.smartcar.util.SystemLogger;
import java.util.ArrayList;
import java.util.List;

/**
 * Emergency SOS System.
 * Allows manual SOS triggering, simulated accident SOS, emergency contact viewing,
 * and persistence of SOS events. Note: Simulated terminal alert only (no real SMS/call).
 */
public class EmergencySOSSystem extends SafetyFeature {
    private final Car car;
    private final AlertManager alertManager;
    private final List<SafetyAlert> sosHistory;

    public EmergencySOSSystem(Car car, AlertManager alertManager) {
        super("Emergency SOS System");
        this.car = car;
        this.alertManager = alertManager;
        this.sosHistory = new ArrayList<>();
        this.active = true;
    }

    @Override
    public void validateSafetyCondition() throws SafetyViolationException {
        if (this.alertTriggered) {
            throw new SafetyViolationException("Active Emergency SOS state! Assistance notified.");
        }
    }

    /**
     * Triggers an Emergency SOS alert, logs date/time, displays contact details, and saves to DB queue.
     */
    public synchronized SafetyAlert triggerSOS(String reason, boolean simulatedAccident) {
        this.alertTriggered = true;
        String eventType = simulatedAccident ? "SOS_ACCIDENT_SIMULATED" : "SOS_MANUAL_ALERT";
        SafetyAlert alert = alertManager.raiseAlert(eventType, AlertSeverity.CRITICAL, reason);
        sosHistory.add(alert);

        if (simulatedAccident) {
            car.setCurrentSpeed(0.0);
            car.getEngine().setRunning(false);
            car.getAirbag().setDeployed(true);
        }

        EmergencyContact contact = car.getEmergencyContact();
        System.out.println(StringFormatter.formatEmergency("EMERGENCY SOS ACTIVATED!"));
        System.out.println("Date & Time       : " + alert.getFormattedTimestamp());
        System.out.println("Trigger Reason    : " + reason);
        System.out.println("Vehicle VIN       : " + car.getVin() + " (" + car.getModelName() + ")");
        System.out.println("Driver            : " + car.getDriverName());
        System.out.println("Emergency Contact : " + contact);
        System.out.println("Status            : Event saved locally and queued for MySQL storage.");
        System.out.println("[SIMULATION NOTE] : No actual phone call or SMS is sent (no external telecom gateway).");

        // Immediately attempt DB flush so emergency record is stored right away
        alertManager.flushPendingAlertsToDatabase();
        return alert;
    }

    public void sosMenuInteractive() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- EMERGENCY SOS & CONTACT SYSTEM ---");
            System.out.println("Registered Contact: " + car.getEmergencyContact());
            System.out.println("SOS History Count : " + sosHistory.size());

            System.out.println("\n1. Activate Manual Emergency SOS Alert");
            System.out.println("2. Simulate Accident & Automatic SOS");
            System.out.println("3. Update Registered Emergency Contact");
            System.out.println("4. View Emergency SOS History");
            System.out.println("5. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 5);
            switch (choice) {
                case 1:
                    String reason = InputValidator.readString("Enter emergency note/reason: ");
                    triggerSOS("Manual SOS: " + reason, false);
                    break;
                case 2:
                    triggerSOS("Simulated severe accident sensor impact detected!", true);
                    break;
                case 3:
                    updateEmergencyContactInteractive();
                    break;
                case 4:
                    displaySOSHistory();
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    private void updateEmergencyContactInteractive() {
        String name = InputValidator.readString("Enter Emergency Contact Name: ");
        String relation = InputValidator.readString("Enter Relationship (e.g. Parent/Friend): ");
        String phone = InputValidator.readString("Enter Contact Phone Number: ");
        car.setEmergencyContact(new EmergencyContact(name, relation, phone));
        System.out.println("Emergency contact updated: " + car.getEmergencyContact());
        SystemLogger.log("Emergency contact updated to " + name);
    }

    public synchronized void displaySOSHistory() {
        System.out.println("\n--- EMERGENCY SOS HISTORY ---");
        if (sosHistory.isEmpty()) {
            System.out.println("No emergency SOS events recorded in this session.");
            return;
        }
        for (int i = 0; i < sosHistory.size(); i++) {
            System.out.println((i + 1) + ". " + sosHistory.get(i));
        }
    }

    public synchronized List<SafetyAlert> getSosHistory() {
        return new ArrayList<>(sosHistory);
    }
}
