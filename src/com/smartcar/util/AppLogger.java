package com.smartcar.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Unified, thread-safe application logger that keeps recent logs in memory
 * and writes clean single-line logs to logs/smartcar_app.log (capped at 256 KB).
 */
public class AppLogger {
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + File.separator + "smartcar_app.log";
    private static final long MAX_LOG_BYTES = 256 * 1024;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> MEMORY_LOGS = new ArrayList<>();

    private AppLogger() {}

    public static synchronized void info(String message) {
        writeLog("INFO", message);
    }

    public static synchronized void warn(String message) {
        writeLog("WARN", message);
    }

    public static synchronized void error(String message) {
        writeLog("ERROR", message);
    }

    // Convenience aliases for dashboard/system events
    public static void log(String message) { info(message); }
    public static void logWarning(String message) { warn(message); }
    public static void logAlert(String message) { error(message); }

    private static void writeLog(String level, String message) {
        String cleanMsg = (message == null) ? "" : message.replaceAll("\\s+", " ").trim();
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String line = String.format("[%s] [%s] [%s] %s",
                timestamp, Thread.currentThread().getName(), level, cleanMsg);

        MEMORY_LOGS.add(line);
        if (MEMORY_LOGS.size() > 200) {
            MEMORY_LOGS.remove(0);
        }

        File dir = new File(LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        File file = new File(LOG_FILE);
        boolean append = !(file.exists() && file.length() > MAX_LOG_BYTES);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, append))) {
            if (!append) {
                writer.write("[" + timestamp + "] [AppLogger] [INFO] Log rotated (exceeded 256 KB limit).");
                writer.newLine();
            }
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[AppLogger] Could not write log file: " + e.getMessage());
        }
    }

    public static synchronized List<String> getRecentAppLogs(int count) {
        int size = MEMORY_LOGS.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(MEMORY_LOGS.subList(start, size));
    }

    public static synchronized void printRecentLogs() {
        System.out.println("\n--- RECENT SYSTEM LOGS ---");
        if (MEMORY_LOGS.isEmpty()) {
            System.out.println("No logs recorded yet.");
            return;
        }
        getRecentAppLogs(5).forEach(log -> System.out.println("  " + log));
    }

    public static String getLogFilePath() {
        return LOG_FILE;
    }
}
