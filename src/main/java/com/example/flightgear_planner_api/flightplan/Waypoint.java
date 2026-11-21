package com.example.flightgear_planner_api.flightplan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint.AltitudeRestriction;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.dto.WaypointDTO;

public class Waypoint {

    private MapPoint point;
    private double distance = 0d;
    private int bearing = 0;
    private int altitude = 0;
    private int altitudeRestriction = 0;
    private AltitudeRestriction restrictionType;
    private int magneticDeclination = 0;
    private String airway;

    protected static final List<MapPointType> notWpType = Arrays.asList(
            MapPointType.LANDING_ZONE_START,
            MapPointType.LANDING_ZONE_END,
            MapPointType.LANDING_ZONE_HELIPAD,
            MapPointType.PORT);

    public Waypoint(MapPoint point, double distance, int bearing, int magneticDeclination, String airway) {
        Objects.requireNonNull(point, "point can't be null");

        if (distance < 0d)
            throw new IllegalArgumentException("distance can't be negative");
        if (bearing < 0d || bearing > 360d)
            throw new IllegalArgumentException("bearing value is out of range");

        this.point = point;
        this.distance = distance;
        this.bearing = bearing;
        this.magneticDeclination = magneticDeclination;
        this.airway = airway;
    }

    public Waypoint(MapPoint point) {
        Objects.requireNonNull(point, "point can't be null");
        this.point = point;
    }

    public MapPoint getPoint() {
        return point;
    }

    public double getDistance() {
        return distance;
    }

    public int getBearing() {
        return bearing;
    }

    public String getAirway() {
        return airway;
    }

    public int getAltitude() {
        return altitude;
    }

    public int getMagneticDeclination() {
        return magneticDeclination;
    }

    public Coordinates getCoordinates() {
        return point.getCoordinates();
    }

    public int getAltitudeRestriction() {
        return altitudeRestriction;
    }

    public AltitudeRestriction getRestrictionType() {
        return restrictionType;
    }

    public WaypointType getType() {
        return WaypointType.WAYPOINT;
    }

    protected void setDistance(double distance) {
        this.distance = distance;
    }

    protected void setBearing(int bearing) {
        this.bearing = bearing;
    }

    protected void setAirway(String usingAirway) {
        if (usingAirway == null || usingAirway.isBlank())
            this.airway = "N/A";
        else
            this.airway = usingAirway;
    }

    protected void setAltitude(int altitude) {
        this.altitude = altitude;
    }

    public void setAltitudeRestriction(int altitudeRestriction) {
        this.altitudeRestriction = altitudeRestriction;
    }

    public void setRestrictionType(AltitudeRestriction restrictionType) {
        this.restrictionType = restrictionType;
    }

    protected void setMagneticDeclination(int magneticDeclination) {
        this.magneticDeclination = magneticDeclination;
    }

    public WaypointDTO toDTO() {
        return new WaypointDTO(point,
                distance,
                bearing,
                altitude == 0 ? null : altitude,
                altitudeRestriction == 0 ? null : altitudeRestriction,
                restrictionType == null ? null : restrictionType,
                magneticDeclination,
                airway == null || airway.isBlank() ? null : airway);
    }

    protected Optional<Element> getWaypointAsXmlElement(Document doc) {
        if (notWpType.contains(point.getMapPointType()))
            return Optional.empty();

        Element wp = doc.createElement("wp");
        {
            Element type = doc.createElement("type");
            type.setAttribute("type", "string");
            type.setTextContent("navaid");
            wp.appendChild(type);

            if (altitudeRestriction > 0) {
                if (restrictionType != null) {
                    Element altRestict = doc.createElement("alt-restrict");
                    altRestict.setAttribute("type", "string");
                    altRestict.setTextContent(restrictionType.toString().toLowerCase());
                    wp.appendChild(altRestict);
                }

                Element altitude = doc.createElement("altitude-ft");
                altitude.setAttribute("type", "double");
                altitude.setTextContent(Integer.toString(altitudeRestriction));
                wp.appendChild(altitude);
            }

            Element ident = doc.createElement("ident");
            ident.setAttribute("type", "string");
            ident.setTextContent(point.getId());
            wp.appendChild(ident);

            Element longitude = doc.createElement("lon");
            longitude.setAttribute("type", "double");
            longitude.setTextContent(Double.toString(point.getCoordinates().getLongitude()));
            wp.appendChild(longitude);

            Element latitude = doc.createElement("lat");
            latitude.setAttribute("type", "double");
            latitude.setTextContent(Double.toString(point.getCoordinates().getLatitude()));
            wp.appendChild(latitude);
        }

        return Optional.of(wp);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();

        builder.append(point.getId()).append(" (").append(point.getMapPointType()).append(")");
        if (point.getMapPointType().equals(MapPointType.NAV_AID))
            builder.append(" [").append(((NavAid) point).getNavAidType().toString()).append("]");
        builder.append(" -> ");
        builder.append(new BigDecimal(distance).setScale(2, RoundingMode.HALF_UP));
        builder.append("nm, ");
        builder.append(Math.round(bearing));
        builder.append("deg, ");
        builder.append(Math.round(altitude));
        builder.append("ft, ");
        builder.append(new BigDecimal(magneticDeclination).setScale(0, RoundingMode.HALF_UP));
        builder.append("deg, ");
        builder.append(airway);

        return builder.toString();
    }

}
