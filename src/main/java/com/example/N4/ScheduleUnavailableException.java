package com.example.N4;

public class ScheduleUnavailableException extends Exception {
    public ScheduleUnavailableException(String message) {
        super(message);
    }

    public ScheduleUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}