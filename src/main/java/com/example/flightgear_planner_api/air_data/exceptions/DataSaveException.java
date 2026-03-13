package com.example.flightgear_planner_api.air_data.exceptions;

public class DataSaveException extends Exception {

    public DataSaveException(String message) {
        super(message);
    }

    public DataSaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
