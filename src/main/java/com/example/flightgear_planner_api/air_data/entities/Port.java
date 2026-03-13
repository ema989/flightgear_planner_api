package com.example.flightgear_planner_api.air_data.entities;

import java.util.List;
import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class Port implements MapPoint {
    private String icao;
    private String name;
    private int elevation;
    private Coordinates coordinates;
    private PortType portType;
    private List<LandRunway> landRnwList;
    private List<Helipad> helipadList;
    private List<WaterRunway> waterRnwlist;
    private List<RadioStation> radioStationList;

    public Port(String icao, String name, int elevation, Coordinates coordinates, PortType portType,
            List<LandRunway> landRnwList, List<Helipad> helipadList, List<WaterRunway> waterRnwlist,
            List<RadioStation> radioStationList) {
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(name, "name can't be null");
        Objects.requireNonNull(coordinates, "coordinates can't be null");
        Objects.requireNonNull(portType, "portType can't be null");

        if (icao.isEmpty())
            throw new IllegalArgumentException("icao can't be null");
        if (name.isEmpty())
            throw new IllegalArgumentException("name can't be null");

        this.icao = icao;
        this.name = name;
        this.elevation = elevation;
        this.coordinates = coordinates;
        this.portType = portType;
        if (landRnwList != null && landRnwList.isEmpty())
            this.landRnwList = null;
        else
            this.landRnwList = landRnwList;
        if (helipadList != null && helipadList.isEmpty())
            this.helipadList = null;
        else
            this.helipadList = helipadList;
        if (waterRnwlist != null && waterRnwlist.isEmpty())
            this.waterRnwlist = null;
        else
            this.waterRnwlist = waterRnwlist;
        if (radioStationList != null && radioStationList.isEmpty())
            this.radioStationList = null;
        else
            this.radioStationList = radioStationList;
    }

    public String getIcao() {
        return icao;
    }

    public String getName() {
        return name;
    }

    public int getElevation() {
        return elevation;
    }

    @Override
    public Coordinates getCoordinates() {
        return coordinates;
    }

    public PortType getPortType() {
        return portType;
    }

    public List<LandRunway> getLandRnwList() {
        return landRnwList;
    }

    public List<Helipad> getHelipadList() {
        return helipadList;
    }

    public List<WaterRunway> getWaterRnwlist() {
        return waterRnwlist;
    }

    public List<RadioStation> getRadioStationList() {
        return radioStationList;
    }

    public enum PortType {
        AIRPORT,
        HELIPORT,
        SEAPORT
    }

    @Override
    public String getId() {
        return icao;
    }

    @Override
    public MapPointType getMapPointType() {
        return MapPointType.PORT;
    }

}
