package com.example.flightgear_planner_api.air_data.interfaces;

import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public interface MapPoint {
    String getId();

    Coordinates getCoordinates();

    MapPointType getMapPointType();
}