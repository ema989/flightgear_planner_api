package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.LandingZoneType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;

public class WaterRunway implements LandingZone {

    private String designation;
    private Coordinates startCoordinates;
    private Coordinates endCoordinates;
    private boolean perimeterBuoys;

    public WaterRunway(String designation, Coordinates startCoordinates, Coordinates endCoordinates,
            boolean perimeterBuoys) {
        Objects.requireNonNull(designation, "designation can't be null");
        Objects.requireNonNull(startCoordinates, "startCoordinates can't be null");
        Objects.requireNonNull(endCoordinates, "endCoordinates can't be null");

        if (designation.isBlank())
            throw new IllegalArgumentException("designation can't be blank");

        this.designation = designation;
        this.startCoordinates = startCoordinates;
        this.endCoordinates = endCoordinates;
        this.perimeterBuoys = perimeterBuoys;
    }

    @Override
    public String getDesignation() {
        return designation;
    }

    public Coordinates getStartCoordinates() {
        return startCoordinates;
    }

    public Coordinates getEndCoordinates() {
        return endCoordinates;
    }

    public boolean isPerimeterBuoys() {
        return perimeterBuoys;
    }

    @Override
    public LandingZoneType getLandingPointType() {
        return LandingZoneType.WATER_RUNWAY;
    }

}
