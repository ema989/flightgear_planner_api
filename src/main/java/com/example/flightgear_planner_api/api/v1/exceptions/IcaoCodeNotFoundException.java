package com.example.flightgear_planner_api.api.v1.exceptions;

public class IcaoCodeNotFoundException extends RuntimeException {

    public IcaoCodeNotFoundException(String message) {
        super(message);
    }

}
