package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class Vor extends NavAid {

    private String frequency;
    private int range;
    private double magneticVariation;

    public Vor(String id, String name, Coordinates coordinates, int elevation, String frequency, int range,
            double magneticVariation) {
        super(id, name, coordinates, elevation);

        Objects.requireNonNull(frequency, "frequency can't be null");

        if (range <= 0)
            throw new IllegalArgumentException("range can't be negative or zero");

        this.frequency = frequency;
        this.range = range;
        this.magneticVariation = magneticVariation;
    }

    public String getFrequency() {
        return frequency;
    }

    public int getRange() {
        return range;
    }

    public double getMagneticVariation() {
        return magneticVariation;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.NAV_AID;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.VOR;
    }

}
