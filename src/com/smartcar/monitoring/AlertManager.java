package com.smartcar.monitoring;

import com.smartcar.database.SafetyAlertDAO;
import com.smartcar.model.AlertSeverity;
import com.smartcar.model.Car;
import com.smartcar.model.SafetyAlert;
import com.smartcar.util.SystemLogger;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * Central thread-safe alert dispatcher using Queue (FIFO pending DB writes)
 * and PriorityQueue (highest-severity alerts prioritized first).
 */
public class AlertManager {
    private final Car car;
    private final SafetyAlertDAO alertDAO;
    private final Queue<SafetyAlert> pendingDbQueue;
    private final PriorityQueue<SafetyAlert> criticalPriorityQueue;
    private final List<SafetyAlert> alertHistory;

    public AlertManager(Car car) {
        this.car = car;
        this.alertDAO = new SafetyAlertDAO();
        this.pendingDbQueue = new LinkedList<>();
        this.criticalPriorityQueue = new PriorityQueue<>();
        this.alertHistory = new ArrayList<>();
    }

    /**
     * Raises a new alert, enqueues it for async DB persistence and priority handling.
     */
    public synchronized SafetyAlert raiseAlert(String type, AlertSeverity severity, String message) {
        SafetyAlert alert = new SafetyAlert(type, severity, message, car.getCurrentSpeed());
        pendingDbQueue.offer(alert);
        criticalPriorityQueue.offer(alert);
        alertHistory.add(alert);
        SystemLogger.logAlert(type + " [" + severity + "]: " + message);
        return alert;
    }

    /**
     * Drains all pending alerts from the FIFO queue and persists them to MySQL.
     * Called asynchronously by the background logging worker.
     */
    public int flushPendingAlertsToDatabase() {
        int flushed = 0;
        while (true) {
            SafetyAlert next;
            synchronized (this) {
                next = pendingDbQueue.poll();
            }
            if (next == null) {
                break;
            }
            alertDAO.saveAlert(car.getVin(), next);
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
     * Returns prioritized alerts ordered from CRITICAL down to LOW without clearing history.
     */
    public synchronized List<SafetyAlert> getPrioritizedAlerts() {
        PriorityQueue<SafetyAlert> copy = new PriorityQueue<>(criticalPriorityQueue);
        List<SafetyAlert> sorted = new ArrayList<>();
        while (!copy.isEmpty()) {
            sorted.add(copy.poll());
        }
        return sorted;
    }

    /**
     * Returns in-memory alert history combined with DB history if MySQL is connected.
     */
    public List<SafetyAlert> getCombinedAlertHistory() {
        List<SafetyAlert> dbAlerts = alertDAO.getAllAlerts(car.getVin());
        if (!dbAlerts.isEmpty()) {
            return dbAlerts;
        }
        synchronized (this) {
            return new ArrayList<>(alertHistory);
        }
    }

    public synchronized List<SafetyAlert> getInMemoryHistory() {
        return new ArrayList<>(alertHistory);
    }
}
