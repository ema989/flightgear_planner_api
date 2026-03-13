package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class Glideslope extends NavAid {

    private String frequency;
    private int range;
    private double bearing;
    private String icao;
    private String runway;

    public Glideslope(String id, String name, Coordinates coordinates, int elevation, String frequency, int range,
            double bearing, String icao, String runway) {
        super(id, name, coordinates, elevation);

        Objects.requireNonNull(frequency, "frequency can't be null");
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(runway, "runway can't be null");

        if (frequency.isEmpty())
            throw new IllegalArgumentException("runway can't be empty");
        if (range <= 0)
            throw new IllegalArgumentException("range can't be negative or zero");
        if (icao.isEmpty())
            throw new IllegalArgumentException("icao can't be empry");
        if (runway.isEmpty())
            throw new IllegalArgumentException("runway can't be empty");

        this.frequency = frequency;
        this.range = range;
        this.bearing = bearing;
        this.icao = icao;
        this.runway = runway;
    }

    public String getFrequency() {
        return frequency;
    }

    public int getRange() {
        return range;
    }

    public double getBearing() {
        return bearing;
    }

    public String getIcao() {
        return icao;
    }

    public String getRunway() {
        return runway;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.NAV_AID;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.GLIDESLOPE;
    }

}
