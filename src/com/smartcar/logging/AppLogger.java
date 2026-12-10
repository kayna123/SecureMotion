package com.smartcar.logging;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-safe application logger that writes operational logs to a local log file,
 * keeping application diagnostics separate from MySQL database records.
 */
public class AppLogger {
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + File.separator + "smartcar_app.log";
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

    private static void writeLog(String level, String message) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String line = String.format("[%s] [%s] [%s] %s",
                timestamp, Thread.currentThread().getName(), level, message);

        MEMORY_LOGS.add(line);
        if (MEMORY_LOGS.size() > 200) {
            MEMORY_LOGS.remove(0);
        }

        File dir = new File(LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            // Avoid crashing the application if the log file cannot be written
            System.err.println("[AppLogger] Could not write log file: " + e.getMessage());
        }
    }

    public static synchronized List<String> getRecentAppLogs(int count) {
        int size = MEMORY_LOGS.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(MEMORY_LOGS.subList(start, size));
    }

    public static String getLogFilePath() {
        return LOG_FILE;
    }
}
