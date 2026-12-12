package com.smartcar.analytics;

import com.smartcar.common.BaseCarSystem;
import com.smartcar.database.TripDAO;
import com.smartcar.model.Car;
import com.smartcar.model.TripRecord;
import com.smartcar.util.InputValidator;
import com.smartcar.util.SystemLogger;
import java.util.ArrayList;
import java.util.List;

/**
 * Fuel Efficiency Analytics module.
 * Tracks trip distance, fuel consumed, calculates average mileage (handling division by zero),
 * compares trips, and persists trip + fuel data using JDBC transactions via TripDAO.
 */
public class FuelEfficiencyAnalytics extends BaseCarSystem {
    private final Car car;
    private final TripDAO tripDAO;
    private final List<TripRecord> tripHistory;

    public FuelEfficiencyAnalytics(Car car) {
        super("Fuel Efficiency Analytics");
        this.car = car;
        this.tripDAO = new TripDAO();
        this.tripHistory = new ArrayList<>();
        this.active = true;
    }

    /**
     * Records a completed trip, updates shared Car odometer/fuel, and persists via TripDAO transaction.
     */
    public synchronized TripRecord recordTrip(double distanceKm, double fuelConsumedLitres) {
        TripRecord trip = new TripRecord(distanceKm, fuelConsumedLitres);
        car.recordTripSegment(distanceKm, fuelConsumedLitres);
        tripHistory.add(trip);

        boolean savedToDb = tripDAO.saveTripWithFuelTransaction(car.getVin(), trip, car.getTotalDistanceKm());
        SystemLogger.log(String.format("Trip recorded: %.1f km, %.2f L, %.2f km/L (DB=%s)",
                trip.getDistanceKm(), trip.getFuelConsumedLitres(), trip.getAverageMileage(), savedToDb));
        return trip;
    }

    /**
     * Finalizes the active driving session trip if any distance was covered.
     */
    public synchronized TripRecord completeActiveDrivingTrip() {
        double dist = car.getCurrentTripDistanceKm();
        double fuel = car.getCurrentTripFuelLitres();
        if (dist <= 0.0 && fuel <= 0.0) {
            return null;
        }
        TripRecord trip = new TripRecord(dist, fuel);
        tripHistory.add(trip);
        tripDAO.saveTripWithFuelTransaction(car.getVin(), trip, car.getTotalDistanceKm());
        car.resetCurrentTrip();
        return trip;
    }

    public void analyticsMenuInteractive() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- FUEL EFFICIENCY ANALYTICS ---");
            System.out.printf("Current Trip Distance : %.1f km%n", car.getCurrentTripDistanceKm());
            System.out.printf("Current Trip Fuel     : %.2f litres%n", car.getCurrentTripFuelLitres());
            System.out.printf("Remaining Fuel Tank   : %.1f%% (%.1f L)%n",
                    car.getFuelTank().getFuelPercentage(), car.getFuelTank().getRemainingLitres());

            System.out.println("\n1. Record & Analyze New Trip");
            System.out.println("2. View Previous Trip Statistics");
            System.out.println("3. Compare Two Trips");
            System.out.println("4. Save Current Active Driving Trip");
            System.out.println("5. Back to Main Menu");

            int choice = InputValidator.readInt("Enter Choice: ", 1, 5);
            switch (choice) {
                case 1:
                    double distance = InputValidator.readDouble("Enter Total Distance travelled (km) [0 - 5000]: ", 0.0, 5000.0);
                    double fuel = InputValidator.readDouble("Enter Fuel Consumed (litres) [0 - 200]: ", 0.0, 200.0);
                    TripRecord trip = recordTrip(distance, fuel);
                    printTripSummary(trip);
                    break;
                case 2:
                    displayTripHistory();
                    break;
                case 3:
                    compareTripsInteractive();
                    break;
                case 4:
                    TripRecord activeTrip = completeActiveDrivingTrip();
                    if (activeTrip == null) {
                        System.out.println("No active driving distance recorded yet.");
                    } else {
                        printTripSummary(activeTrip);
                    }
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    public void printTripSummary(TripRecord trip) {
        System.out.println("\n--- TRIP EFFICIENCY SUMMARY ---");
        System.out.printf("Total Distance : %.1f km%n", trip.getDistanceKm());
        System.out.printf("Fuel Consumed  : %.2f litres%n", trip.getFuelConsumedLitres());
        if (trip.getFuelConsumedLitres() <= 0.0) {
            System.out.println("Average Mileage: N/A (Fuel consumed is 0 litres - division by zero avoided)");
        } else {
            System.out.printf("Average Mileage: %.2f km/litre%n", trip.getAverageMileage());
        }
    }

    public void displayTripHistory() {
        List<TripRecord> trips = getCombinedTripHistory();
        System.out.println("\n--- TRIP EFFICIENCY HISTORY ---");
        if (trips.isEmpty()) {
            System.out.println("No trips recorded yet.");
            return;
        }
        double totalDist = 0.0;
        double totalFuel = 0.0;
        for (int i = 0; i < trips.size(); i++) {
            TripRecord t = trips.get(i);
            System.out.println((i + 1) + ". " + t);
            totalDist += t.getDistanceKm();
            totalFuel += t.getFuelConsumedLitres();
        }
        double overallAvg = TripRecord.calculateMileage(totalDist, totalFuel);
        System.out.printf("\nOverall Cumulative -> Distance: %.1f km | Fuel: %.2f L | Avg Mileage: %.2f km/L%n",
                totalDist, totalFuel, overallAvg);
    }

    private void compareTripsInteractive() {
        List<TripRecord> trips = getCombinedTripHistory();
        if (trips.size() < 2) {
            System.out.println("Need at least 2 recorded trips to compare efficiency.");
            return;
        }
        displayTripHistory();
        int idx1 = InputValidator.readInt("Select First Trip # (1-" + trips.size() + "): ", 1, trips.size()) - 1;
        int idx2 = InputValidator.readInt("Select Second Trip # (1-" + trips.size() + "): ", 1, trips.size()) - 1;

        TripRecord t1 = trips.get(idx1);
        TripRecord t2 = trips.get(idx2);
        double diff = t2.getAverageMileage() - t1.getAverageMileage();

        System.out.println("\n--- TRIP EFFICIENCY COMPARISON ---");
        System.out.printf("Trip #%d Mileage : %.2f km/L%n", idx1 + 1, t1.getAverageMileage());
        System.out.printf("Trip #%d Mileage : %.2f km/L%n", idx2 + 1, t2.getAverageMileage());
        if (Math.abs(diff) < 0.01) {
            System.out.println("Result: Both trips achieved identical fuel efficiency.");
        } else if (diff > 0) {
            System.out.printf("Result: Trip #%d was MORE efficient by +%.2f km/L.%n", idx2 + 1, diff);
        } else {
            System.out.printf("Result: Trip #%d was MORE efficient by +%.2f km/L.%n", idx1 + 1, Math.abs(diff));
        }
    }

    public List<TripRecord> getCombinedTripHistory() {
        List<TripRecord> dbTrips = tripDAO.getTripHistory(car.getVin());
        if (!dbTrips.isEmpty()) {
            return dbTrips;
        }
        synchronized (this) {
            return new ArrayList<>(tripHistory);
        }
    }

    public synchronized List<TripRecord> getInMemoryTrips() {
        return new ArrayList<>(tripHistory);
    }
}
