package com.smartcar.util;

import com.smartcar.logging.AppLogger;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-safe system event logger using Java Collections Framework (ArrayList).
 * Bridges in-memory dashboard events with AppLogger file logging.
 */
public class SystemLogger {
    private static final List<String> eventLogs = new ArrayList<>();

    private SystemLogger() {}

    public static synchronized void log(String message) {
        String entry = "[INFO] " + message;
        eventLogs.add(entry);
        AppLogger.info(message);
    }

    public static synchronized void logWarning(String message) {
        String entry = "[WARN] " + message;
        eventLogs.add(entry);
        AppLogger.warn(message);
    }

    public static synchronized void logAlert(String message) {
        String entry = "[ALERT] " + message;
        eventLogs.add(entry);
        AppLogger.error(message);
    }

    public static synchronized List<String> getRecentLogs(int count) {
        int size = eventLogs.size();
        int startIndex = Math.max(0, size - count);
        return new ArrayList<>(eventLogs.subList(startIndex, size));
    }

    public static synchronized void printRecentLogs() {
        System.out.println("\n--- RECENT SYSTEM LOGS ---");
        if (eventLogs.isEmpty()) {
            System.out.println("No logs recorded yet.");
            return;
        }
        List<String> recent = getRecentLogs(5);
        for (String log : recent) {
            System.out.println("  " + log);
        }
    }
}
