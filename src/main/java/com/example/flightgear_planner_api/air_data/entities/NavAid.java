package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public abstract class NavAid implements MapPoint {

    private Coordinates coordinates;
    private int elevation;
    private String id;
    private String name;

    public NavAid(String id, String name, Coordinates coordinates, int elevation) {
        Objects.requireNonNull(id, "id can't be null");
        Objects.requireNonNull(name, "name can't be null");
        Objects.requireNonNull(coordinates);

        if (id.isBlank())
            throw new IllegalArgumentException("id can't be blank");
        if (name.isBlank())
            throw new IllegalArgumentException("name can't be blank");

        this.id = id;
        this.name = name;
        this.coordinates = coordinates;
        this.elevation = elevation;
    }

    @Override
    public Coordinates getCoordinates() {
        return coordinates;
    }

    public int getElevation() {
        return elevation;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public abstract NavAidType getNavAidType();

    @Override
    public int hashCode() {
        return Objects.hash(elevation, id, name);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        NavAid other = (NavAid) obj;
        return other.coordinates.equals(coordinates) && other.elevation == elevation && other.id.equals(id)
                && other.name.equals(name);
    }

    public enum NavAidType {
        // Localizers
        ILS_CAT_I(0),
        ILS_CAT_II(0),
        ILS_CAT_III(0),
        LOC(1),
        LDA(1),
        SDF(1),
        MARKER_BEACON_OM(0),
        MARKER_BEACON_MM(0),
        MARKER_BEACON_IM(0),
        // Dme
        DME(1),
        // Glideslope
        GLIDESLOPE(0),
        // Ndb
        NDB(2),
        NDB_DME(3),
        // Vors
        VOR(4),
        VOR_DME(5),
        VORTAC(6);

        private final int priority;

        NavAidType(int priority) {
            this.priority = priority;
        }

        public int getPriority() {
            return priority;
        }
    }

}
