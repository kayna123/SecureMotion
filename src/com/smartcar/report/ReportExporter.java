package com.smartcar.report;

import com.smartcar.logging.AppLogger;
import com.smartcar.model.Car;
import com.smartcar.model.SafetyAlert;
import com.smartcar.model.TripRecord;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * File-handling utility that exports Trip Efficiency Reports and Safety Alert Reports
 * to local text files inside the reports/ directory.
 */
public class ReportExporter {
    private static final String REPORT_DIR = "reports";
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /**
     * Exports trip history and fuel efficiency analytics to a text file.
     */
    public String exportTripReport(Car car, List<TripRecord> trips) throws IOException {
        ensureReportDirectory();
        String fileName = REPORT_DIR + File.separator + "trip_report_" + LocalDateTime.now().format(FILE_TS) + ".txt";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("============================================================");
            writer.newLine();
            writer.write(" SMART CAR SAFETY SYSTEM - TRIP & FUEL EFFICIENCY REPORT");
            writer.newLine();
            writer.write("============================================================");
            writer.newLine();
            writer.write("VIN          : " + car.getVin());
            writer.newLine();
            writer.write("Model        : " + car.getModelName());
            writer.newLine();
            writer.write("Driver       : " + car.getDriverName());
            writer.newLine();
            writer.write("Odometer     : " + String.format("%.1f km", car.getTotalDistanceKm()));
            writer.newLine();
            writer.write("Generated At : " + LocalDateTime.now());
            writer.newLine();
            writer.write("------------------------------------------------------------");
            writer.newLine();

            if (trips == null || trips.isEmpty()) {
                writer.write("No trips recorded in history.");
                writer.newLine();
            } else {
                double totalDist = 0.0;
                double totalFuel = 0.0;
                for (int i = 0; i < trips.size(); i++) {
                    TripRecord t = trips.get(i);
                    writer.write((i + 1) + ". " + t.toString());
                    writer.newLine();
                    totalDist += t.getDistanceKm();
                    totalFuel += t.getFuelConsumedLitres();
                }
                writer.write("------------------------------------------------------------");
                writer.newLine();
                writer.write(String.format("TOTAL DISTANCE: %.1f km | TOTAL FUEL: %.2f L | OVERALL AVG: %.2f km/L",
                        totalDist, totalFuel, TripRecord.calculateMileage(totalDist, totalFuel)));
                writer.newLine();
            }
        }
        AppLogger.info("Exported trip report to " + fileName);
        return fileName;
    }

    /**
     * Exports safety alerts (including prioritized view) to a text file.
     */
    public String exportSafetyReport(Car car, List<SafetyAlert> alerts) throws IOException {
        ensureReportDirectory();
        String fileName = REPORT_DIR + File.separator + "safety_report_" + LocalDateTime.now().format(FILE_TS) + ".txt";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("============================================================");
            writer.newLine();
            writer.write(" SMART CAR SAFETY SYSTEM - SAFETY ALERT REPORT");
            writer.newLine();
            writer.write("============================================================");
            writer.newLine();
            writer.write("VIN               : " + car.getVin());
            writer.newLine();
            writer.write("Driver            : " + car.getDriverName());
            writer.newLine();
            writer.write("Speed Violations  : " + car.getSpeedViolationCount());
            writer.newLine();
            writer.write("Generated At      : " + LocalDateTime.now());
            writer.newLine();
            writer.write("------------------------------------------------------------");
            writer.newLine();

            if (alerts == null || alerts.isEmpty()) {
                writer.write("No safety alerts recorded.");
                writer.newLine();
            } else {
                for (int i = 0; i < alerts.size(); i++) {
                    writer.write((i + 1) + ". " + alerts.get(i).toString());
                    writer.newLine();
                }
            }
        }
        AppLogger.info("Exported safety report to " + fileName);
        return fileName;
    }

    private void ensureReportDirectory() throws IOException {
        File dir = new File(REPORT_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Unable to create reports directory: " + REPORT_DIR);
        }
    }
}
