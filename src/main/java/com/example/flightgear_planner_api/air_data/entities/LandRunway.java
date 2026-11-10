package com.example.flightgear_planner_api.air_data.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.LandingZoneType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;

public class LandRunway implements LandingZone {

    private String designation;
    private Coordinates startCoordinates;
    private Coordinates endCoordinates;
    private List<NavAid> navAidList;

    public LandRunway(String designation, Coordinates startCoordinates, Coordinates endCoordinates) {
        Objects.requireNonNull(designation, "designation can't be null");
        Objects.requireNonNull(startCoordinates, "startCoordinates can't be null");
        Objects.requireNonNull(endCoordinates, "endCoordinates can't be null");

        if (designation.isBlank())
            throw new IllegalArgumentException("designation can't be blank");

        this.designation = designation;
        this.startCoordinates = startCoordinates;
        this.endCoordinates = endCoordinates;
    }

    @Override
    public String getDesignation() {
        return designation;
    }

    public Coordinates getStartCoordinates() {
        return startCoordinates;
    }

    public Coordinates getEndCoordinates() {
        return endCoordinates;
    }

    public synchronized boolean addNavAid(NavAid navAid) {
        Objects.requireNonNull(navAid, "navAid can't be null");

        if (navAidList == null)
            navAidList = new ArrayList<>(1);
        return navAidList.add(navAid);
    }

    public List<? extends NavAid> getNavAidList() {
        return navAidList;
    }

    @Override
    public LandingZoneType getLandingPointType() {
        return LandingZoneType.LAND_RUNWAY;
    }

}
