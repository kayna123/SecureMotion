package com.smartcar.main;

import com.smartcar.controller.CarMenuController;
import com.smartcar.database.DBConnection;
import com.smartcar.logging.AppLogger;
import com.smartcar.model.Car;
import com.smartcar.security.PinAuthenticationSystem;
import com.smartcar.util.StringFormatter;

/**
 * Main application entry point for Smart Car Safety and Control System.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println(StringFormatter.createHeader("SMART CAR SAFETY & CONTROL SYSTEM"));
        System.out.println("  Educational Automotive Simulation Platform (Core Java + JDBC + Multithreading)");
        System.out.println("  Second-Year B.Tech Java Project\n");

        // Load external database configuration without crashing if MySQL is offline
        DBConnection.loadConfig();
        AppLogger.info("Application started.");

        // Single shared thread-safe car state
        Car car = new Car();

        // Security Authentication
        PinAuthenticationSystem authSystem = new PinAuthenticationSystem(car);
        boolean isAuthenticated = authSystem.authenticateInteractive();

        if (isAuthenticated) {
            CarMenuController controller = new CarMenuController(car);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                controller.getMonitorManager().stopMonitoring();
                AppLogger.info("JVM shutdown hook completed.");
            }));
            controller.startMenuLoop();
        } else {
            System.out.println("\n[SYSTEM TERMINATED]: Car immobilized due to security lockout.");
            System.out.println("Please contact authorized service center with vehicle ownership proof.");
            AppLogger.warn("Application terminated due to PIN lockout.");
        }
    }
}
