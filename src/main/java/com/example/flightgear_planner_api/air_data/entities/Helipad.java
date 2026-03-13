package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.LandingZoneType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;

public class Helipad implements LandingZone {

    private String designation;
    private Coordinates coordinates;
    private double trueHeading;

    public Helipad(String designation, Coordinates coordinates, double trueHeading) {
        Objects.requireNonNull(designation, "designation can't be null");
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (designation.isEmpty())
            throw new IllegalArgumentException("designation can't be empty");

        this.designation = designation;
        this.coordinates = coordinates;
        this.trueHeading = trueHeading;
    }

    @Override
    public String getDesignation() {
        return designation;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public double getTrueHeading() {
        return trueHeading;
    }

    @Override
    public LandingZoneType getLandingPointType() {
        return LandingZoneType.HELIPAD;
    }

}
