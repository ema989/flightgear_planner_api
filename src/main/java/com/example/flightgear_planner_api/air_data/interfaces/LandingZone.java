package com.example.flightgear_planner_api.air_data.interfaces;

import com.example.flightgear_planner_api.air_data.enums.LandingZoneType;

public interface LandingZone {
    String getDesignation();

    LandingZoneType getLandingPointType();
}
