package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class Fix implements MapPoint {

    private Coordinates coordinates;
    private String id;

    public Fix(String id, Coordinates coordinates) {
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
        return MapPointType.FIX;
    }

    @Override
    public String toString() {
        return id + " (" + coordinates.getLatitude() + " , " + coordinates.getLongitude() + ")";
    }

}
