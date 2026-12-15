-- Smart Car Safety System - Complete MySQL Database Setup Script
-- Run this script in MySQL Workbench or MySQL CLI before connecting from Java.

CREATE DATABASE IF NOT EXISTS smart_car_safety1;
USE smart_car_safety1;

-- 1. Car Details
CREATE TABLE IF NOT EXISTS car_details (
    car_id INT AUTO_INCREMENT PRIMARY KEY,
    vin VARCHAR(50) NOT NULL UNIQUE,
    model_name VARCHAR(100) NOT NULL,
    total_distance_km DOUBLE NOT NULL DEFAULT 0.0,
    speed_limit_kmh DOUBLE NOT NULL DEFAULT 80.0,
    fuel_percentage DOUBLE NOT NULL DEFAULT 65.0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Driver Details
CREATE TABLE IF NOT EXISTS driver_details (
    driver_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    driver_name VARCHAR(100) NOT NULL,
    emergency_contact_name VARCHAR(100) NOT NULL,
    emergency_contact_phone VARCHAR(30) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 3. Trip History
CREATE TABLE IF NOT EXISTS trip_history (
    trip_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    distance_km DOUBLE NOT NULL,
    fuel_consumed_litres DOUBLE NOT NULL,
    average_mileage DOUBLE NOT NULL,
    trip_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 4. Safety Alerts (Drowsiness, Speed Violations, SOS, Collision, Tyre Alerts)
CREATE TABLE IF NOT EXISTS safety_alerts (
    alert_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    alert_type VARCHAR(60) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message VARCHAR(255) NOT NULL,
    vehicle_speed DOUBLE NOT NULL DEFAULT 0.0,
    alert_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 5. Vehicle Logs (Periodic background telemetry snapshots)
CREATE TABLE IF NOT EXISTS vehicle_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    engine_status VARCHAR(30) NOT NULL,
    speed_kmh DOUBLE NOT NULL,
    fuel_percentage DOUBLE NOT NULL,
    gear_mode VARCHAR(20) NOT NULL,
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 6. Tyre Pressure Logs
CREATE TABLE IF NOT EXISTS tyre_pressure_logs (
    tyre_log_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    tyre_position VARCHAR(30) NOT NULL,
    pressure_psi DOUBLE NOT NULL,
    tyre_status VARCHAR(20) NOT NULL,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 7. Maintenance History
CREATE TABLE IF NOT EXISTS maintenance_history (
    maintenance_id INT AUTO_INCREMENT PRIMARY KEY,
    car_vin VARCHAR(50) NOT NULL,
    component_name VARCHAR(60) NOT NULL,
    health_status VARCHAR(40) NOT NULL,
    recommendation VARCHAR(255) NOT NULL,
    odometer_km DOUBLE NOT NULL,
    service_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- 8. Fuel Consumption Records
CREATE TABLE IF NOT EXISTS fuel_consumption (
    fuel_id INT AUTO_INCREMENT PRIMARY KEY,
    trip_id INT NOT NULL,
    car_vin VARCHAR(50) NOT NULL,
    litres_consumed DOUBLE NOT NULL,
    mileage_km_per_litre DOUBLE NOT NULL,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (trip_id) REFERENCES trip_history(trip_id) ON DELETE CASCADE,
    FOREIGN KEY (car_vin) REFERENCES car_details(vin) ON DELETE CASCADE
);

-- Seed initial car & driver record (Safe idempotent insert)
INSERT IGNORE INTO car_details (vin, model_name, total_distance_km, speed_limit_kmh, fuel_percentage)
VALUES ('SC2026-JAVA-9988', 'SmartCar Sedan GT', 14200.0, 80.0, 65.0);

INSERT INTO driver_details (car_vin, driver_name, emergency_contact_name, emergency_contact_phone)
SELECT 'SC2026-JAVA-9988', 'Angel', 'Mokshika Sharma', '+91-9876543210'
WHERE NOT EXISTS (
    SELECT 1 FROM driver_details WHERE car_vin = 'SC2026-JAVA-9988'
);
