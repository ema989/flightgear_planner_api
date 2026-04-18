package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class CustomMapPoint implements MapPoint {

    private String id;
    private Coordinates coordinates;
    private MapPointType mapPointType;

    public CustomMapPoint(String id, Coordinates coordinates, MapPointType mapPointType) {
        this.id = Objects.requireNonNull(id, "id can't be null");
        this.coordinates = Objects.requireNonNull(coordinates, "coordinates can't be null");
        this.mapPointType = Objects.requireNonNull(mapPointType, "mapPointType can't be null");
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
        return mapPointType;
    }

}
