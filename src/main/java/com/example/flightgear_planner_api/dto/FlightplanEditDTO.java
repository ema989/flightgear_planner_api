package com.example.flightgear_planner_api.dto;

import java.util.List;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public record FlightplanEditDTO(
        long planId,
        List<RoutePoint> routePoints) {

    public record RoutePoint(
            String id,
            PointCoordinates coordinates,
            MapPointType mapPointType,
            String navAidType) {
    }

    public record PointCoordinates(Double latitude, Double longitude) {
    }
}
