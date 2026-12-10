package com.smartcar.exception;

/**
 * Custom checked exception thrown when database operations fail.
 */
public class DatabaseException extends CarException {
    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
