package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class Intersection implements MapPoint {

    private String id;
    private Coordinates coordinates;

    public Intersection(String id, Coordinates coordinates) {
        Objects.requireNonNull(id, "id can't be null");
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (id.isEmpty())
            throw new IllegalArgumentException("id can't be empty");

        this.id = id;
        this.coordinates = coordinates;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public Coordinates getCoordinates() {
        return coordinates;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.INTERSECTION;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Intersection))
            return false;

        Intersection temp = (Intersection) obj;

        return id.equals(temp.id) && coordinates.equals(temp.coordinates);
    }

    @Override
    public int hashCode() {
        return id.hashCode() + (int) Math.round(coordinates.getLatitude())
                + (int) Math.round(coordinates.getLongitude());
    }

}
