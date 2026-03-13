package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class Dme extends NavAid {

    private String frequency;
    private int minimumRange;
    private double bias;
    private DmeType type;
    private NavAidType associatedWith;

    public Dme(String id, String name, Coordinates coordinates, int elevation, String frequency, int minimumRange,
            double bias, DmeType type, NavAidType associatedWith) {
        super(id, name, coordinates, elevation);

        Objects.requireNonNull(frequency, "frequency can't be null");

        if (minimumRange <= 0)
            throw new IllegalArgumentException("minimumRange can't be negative or zero");
        if (this.getClass().equals(Dme.class) && type == null)
            throw new NullPointerException("type can't be null");
        if (this.getClass().equals(Dme.class) && type.equals(DmeType.ILS_DME))
            throw new IllegalTypeAssociation("DME-ILS have a specific subclass");

        if (associatedWith != null) {
            switch (associatedWith) {
                case NDB_DME -> {
                }
                case VORTAC -> {
                }
                case VOR_DME -> {
                }
                default ->
                    throw new IllegalTypeAssociation("A ndb can't be associate with " + associatedWith.toString());
            }
        }

        this.frequency = frequency;
        this.minimumRange = minimumRange;
        this.bias = bias;
        this.type = type;
        this.associatedWith = associatedWith;
    }

    public String getFrequency() {
        return frequency;
    }

    public int getMinimumRange() {
        return minimumRange;
    }

    public double getBias() {
        return bias;
    }

    public DmeType getType() {
        return type;
    }

    public NavAidType getAssociatedWith() {
        return associatedWith;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.NAV_AID;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.DME;
    }

    /*********
     * ENUMS *
     *********/

    public enum DmeType {
        DME,
        ILS_DME,
        NDB_DME,
        TACAN
    }

    /**************
     * EXCEPTIONS *
     **************/

    public class IllegalTypeAssociation extends RuntimeException {

        public IllegalTypeAssociation() {
            super();
        }

        public IllegalTypeAssociation(String message) {
            super(message);
        }

    }

}
