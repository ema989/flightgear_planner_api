package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class Localizer extends NavAid {

    private NavAidType type;
    private String frequency;
    private int range;
    private double bearing;
    private String icao;
    private String runway;
    private Dme dme;

    public Localizer(String id, String name, Coordinates coordinates, int elevation, NavAidType type, String frequency,
            int range, double bearing, String icao, String runway) {
        super(id, name, coordinates, elevation);

        Objects.requireNonNull(type, "type can't be null");
        Objects.requireNonNull(frequency, "frequency can't be null");
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(runway, "runway can't be null");

        if (frequency.isBlank())
            throw new IllegalArgumentException("frequency can't be blank");
        if (icao.isBlank())
            throw new IllegalArgumentException("icao can't be blank");
        if (runway.isBlank())
            throw new IllegalArgumentException("runway can't be blank");

        this.type = type;
        this.frequency = frequency;
        this.range = range;
        this.bearing = bearing;
        this.icao = icao;
        this.runway = runway;
    }

    public NavAidType getType() {
        return type;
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

    public Dme getDme() {
        return dme;
    }

    public void setDme(Dme dme) {
        if (!(type == NavAidType.ILS_CAT_I || type == NavAidType.ILS_CAT_II || type == NavAidType.ILS_CAT_III))
            throw new DmeNotAllowedException("dme can be associate only with an ils localizer");

        this.dme = dme;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.NAV_AID;
    }

    @Override
    public NavAidType getNavAidType() {
        return type;
    }

    /**************
     * EXCEPTIONS *
     **************/

    public class DmeNotAllowedException extends RuntimeException {

        public DmeNotAllowedException() {
            super();
        }

        public DmeNotAllowedException(String message) {
            super(message);
        }

    }

}
