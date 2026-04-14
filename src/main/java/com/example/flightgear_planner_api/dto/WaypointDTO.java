package com.example.flightgear_planner_api.dto;

import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint.AltitudeRestriction;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public record WaypointDTO(
        MapPoint point,
        Double distance,
        Integer bearing,
        Integer altitude,
        Integer altitudeRestriction,
        AltitudeRestriction restrictionType,
        Integer magneticDeclination,
        String airway) {
}
