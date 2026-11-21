package com.example.flightgear_planner_api.flightplan;

import java.util.Optional;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class IntcWaypoint extends Waypoint {

    private double radialDeg = 0;
    private double distanceNm = 0;

    public IntcWaypoint(MapPoint point, double radialDeg, double distanceNm) {
        super(point);

        if (radialDeg < 0d || radialDeg > 360d)
            throw new IllegalArgumentException("Radial degree can't be minus than 0 or greater than 360");
        if (distanceNm <= 0d)
            throw new IllegalArgumentException("distanceNm can't be zero or negative");

        this.radialDeg = radialDeg;
        this.distanceNm = distanceNm;
    }

    public IntcWaypoint(Waypoint waypoint, double radialDeg, double distanceNm) {
        super(waypoint.getPoint(), waypoint.getDistance(), waypoint.getBearing(), waypoint.getMagneticDeclination(),
                waypoint.getAirway());

        if (radialDeg < 0d || radialDeg > 360d)
            throw new IllegalArgumentException("Radial degree can't be minus than 0 or greater than 360");
        if (distanceNm <= 0d)
            throw new IllegalArgumentException("distanceNm can't be zero or negative");

        this.radialDeg = radialDeg;
        this.distanceNm = distanceNm;
    }

    public IntcWaypoint(MapPoint point, double distance, int bearing, int magneticDeclination, String airway,
            int radialDeg, double distanceNm) {
        super(point, distance, bearing, magneticDeclination, airway);

        if (radialDeg < 0 || radialDeg > 360)
            throw new IllegalArgumentException("Radial degree can't be minus than 0 or greater than 360");
        if (distanceNm <= 0)
            throw new IllegalArgumentException("distanceNm can't be zero or negative");

        this.radialDeg = radialDeg;
        this.distanceNm = distanceNm;
    }

    public double getRadialDeg() {
        return radialDeg;
    }

    public double getDistanceNm() {
        return distanceNm;
    }

    @Override
    protected Optional<Element> getWaypointAsXmlElement(Document doc) {
        if (notWpType.contains(getPoint().getMapPointType()))
            return Optional.empty();

        Element wp = doc.createElement("wp");
        {
            Element type = doc.createElement("type");
            type.setAttribute("type", "string");
            type.setTextContent("offset-navaid");
            wp.appendChild(type);

            if (getAltitudeRestriction() > 0) {
                if (getRestrictionType() != null) {
                    Element altRestict = doc.createElement("alt-restrict");
                    altRestict.setAttribute("type", "string");
                    altRestict.setTextContent(getRestrictionType().toString().toLowerCase());
                    wp.appendChild(altRestict);
                }

                Element altitude = doc.createElement("altitude-ft");
                altitude.setAttribute("type", "double");
                altitude.setTextContent(Integer.toString(getAltitudeRestriction()));
                wp.appendChild(altitude);
            }

            Element ident = doc.createElement("ident");
            ident.setAttribute("type", "string");
            ident.setTextContent(getPoint().getId());
            wp.appendChild(ident);

            Element longitude = doc.createElement("lon");
            longitude.setAttribute("type", "double");
            longitude.setTextContent(Double.toString(getPoint().getCoordinates().getLongitude()));
            wp.appendChild(longitude);

            Element latitude = doc.createElement("lat");
            latitude.setAttribute("type", "double");
            latitude.setTextContent(Double.toString(getPoint().getCoordinates().getLatitude()));
            wp.appendChild(latitude);

            Element radial = doc.createElement("radial-deg");
            radial.setAttribute("type", "double");
            radial.setTextContent(Double.toString(radialDeg));
            wp.appendChild(radial);

            Element distance = doc.createElement("distance-nm");
            distance.setAttribute("type", "double");
            distance.setTextContent(Double.toString(distanceNm));
            wp.appendChild(distance);
        }

        return Optional.of(wp);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder(super.toString());

        builder.append(", ")
                .append(radialDeg)
                .append("deg, ")
                .append(distanceNm)
                .append("nm");

        return builder.toString();
    }

}
