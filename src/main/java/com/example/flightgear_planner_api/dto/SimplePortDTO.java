package com.example.flightgear_planner_api.dto;

import java.util.List;

import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.RadioStation;

public record SimplePortDTO(
        String icao,
        String name,
        int elevation,
        double latitude,
        double longitude,
        String type,
        List<String> runwayDenominations,
        List<String> waterDenominations,
        List<String> helpadiDenominations,
        List<RadioStation> radioList) {

    public static SimplePortDTO convertToDTO(Port port) {
        List<String> runwayDenominations = port.getLandRnwList() == null ? List.of()
                : port.getLandRnwList().stream().map(rnw -> rnw.getDesignation()).toList();
        List<String> waterDenominations = port.getWaterRnwlist() == null ? List.of()
                : port.getWaterRnwlist().stream().map(rnw -> rnw.getDesignation()).toList();
        List<String> helpadiDenominations = port.getHelipadList() == null ? List.of()
                : port.getHelipadList().stream().map(pad -> pad.getDesignation()).toList();
        List<RadioStation> radioList = port.getRadioStationList() == null ? List.of() : port.getRadioStationList();

        return new SimplePortDTO(
                port.getIcao(),
                port.getName(),
                port.getElevation(),
                port.getCoordinates().getLatitude(),
                port.getCoordinates().getLongitude(),
                port.getPortType().toString(),
                runwayDenominations,
                waterDenominations,
                helpadiDenominations,
                radioList);
    }

}
