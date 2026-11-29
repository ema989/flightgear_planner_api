package com.example.flightgear_planner_api.api.v1.exceptions;

public class LandingZoneNotFoundException extends RuntimeException {

    public LandingZoneNotFoundException(String message) {
        super(message);
    }

}
