package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class MarkerBeacon extends NavAid {

    private NavAidType type;
    private double bearing;
    private String icao;
    private String runway;

    public MarkerBeacon(String id, String name, Coordinates coordinates, int elevation, NavAidType type, double bearing,
            String icao, String runway) {
        super(id, name, coordinates, elevation);

        Objects.requireNonNull(type, "type can't be null");
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(runway, "runway can't be null");

        if (icao.isBlank())
            throw new IllegalArgumentException("icao can't be blank");
        if (runway.isBlank())
            throw new IllegalArgumentException("runway can't be blank");

        this.type = type;
        this.bearing = bearing;
        this.icao = icao;
        this.runway = runway;
    }

    public NavAidType getType() {
        return type;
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
        return type;
    }

}
