package com.smartcar.monitoring;

import com.smartcar.database.CarDAO;
import com.smartcar.database.DBConnection;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.SafetyAlert;
import com.smartcar.util.AppLogger;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * Central thread-safe alert dispatcher using Queue (FIFO pending DB writes),
 * PriorityQueue (highest severity first), and Java 8+ lambda expressions.
 */
public class AlertManager {
    private final Car car;
    private final CarDAO carDAO;
    private final Queue<SafetyAlert> pendingDbQueue;
    private final PriorityQueue<SafetyAlert> criticalPriorityQueue;
    private final List<SafetyAlert> alertHistory;

    public AlertManager(Car car) {
        this.car = car;
        this.carDAO = new CarDAO();
        this.pendingDbQueue = new LinkedList<>();
        this.criticalPriorityQueue = new PriorityQueue<>();
        this.alertHistory = new ArrayList<>();
    }

    public synchronized SafetyAlert raiseAlert(String type, AlertSeverity severity, String message) {
        SafetyAlert alert = new SafetyAlert(type, severity, message, car.getCurrentSpeed());
        pendingDbQueue.offer(alert);
        criticalPriorityQueue.offer(alert);
        alertHistory.add(alert);
        AppLogger.logAlert(type + " [" + severity + "]: " + message);
        return alert;
    }

    /**
     * Flushes queued alerts to MySQL when database is online.
     */
    public int flushPendingAlertsToDatabase() {
        if (DBConnection.isOfflineMode()) {
            return 0;
        }
        int flushed = 0;
        while (true) {
            SafetyAlert next;
            synchronized (this) {
                next = pendingDbQueue.peek();
            }
            if (next == null) {
                break;
            }
            if (!carDAO.saveAlert(car.getVin(), next)) {
                break; // Stop immediately if DB becomes unreachable
            }
            synchronized (this) {
                pendingDbQueue.poll();
            }
            flushed++;
        }
        return flushed;
    }

    public synchronized int getPendingQueueSize() {
        return pendingDbQueue.size();
    }

    public synchronized SafetyAlert peekHighestPriorityAlert() {
        return criticalPriorityQueue.peek();
    }

    /**
     * Returns alerts sorted from CRITICAL down to LOW using a lambda Comparator.
     */
    public synchronized List<SafetyAlert> getPrioritizedAlerts() {
        return alertHistory.stream()
                .sorted((a, b) -> a.compareTo(b))
                .toList();
    }

    /**
     * Filters alerts by severity using a lambda predicate.
     */
    public synchronized List<SafetyAlert> getAlertsBySeverity(AlertSeverity severity) {
        return alertHistory.stream()
                .filter(alert -> alert.getSeverity() == severity)
                .toList();
    }

    public List<SafetyAlert> getCombinedAlertHistory() {
        List<SafetyAlert> dbAlerts = carDAO.getAllAlerts(car.getVin());
        if (!dbAlerts.isEmpty()) {
            return dbAlerts;
        }
        return getInMemoryHistory();
    }

    public synchronized List<SafetyAlert> getInMemoryHistory() {
        return new ArrayList<>(alertHistory);
    }
}
