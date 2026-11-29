package com.example.flightgear_planner_api.api.v1.exceptions;

public class ApproachNotFoundException extends RuntimeException {

    public ApproachNotFoundException(String name) {
        super(name);
    }

}
