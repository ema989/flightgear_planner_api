package com.example.flightgear_planner_api.utilities;

import java.util.Set;

import com.example.flightgear_planner_api.air_data.entities.Dme;
import com.example.flightgear_planner_api.air_data.entities.Glideslope;
import com.example.flightgear_planner_api.air_data.entities.Localizer;
import com.example.flightgear_planner_api.air_data.entities.MarkerBeacon;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.NavAid.NavAidType;
import com.example.flightgear_planner_api.air_data.entities.Ndb;
import com.example.flightgear_planner_api.air_data.entities.NdbDme;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.entities.Vor;
import com.example.flightgear_planner_api.air_data.entities.VorDme;
import com.example.flightgear_planner_api.air_data.entities.VorTac;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public final class MapUtilities {

    private final static Set<NavAidType> runwayNavAidTypeAllowed = Set.of(
            NavAidType.ILS_CAT_I,
            NavAidType.ILS_CAT_II,
            NavAidType.ILS_CAT_III,
            NavAidType.LDA,
            NavAidType.LOC,
            NavAidType.NDB,
            NavAidType.NDB_DME,
            NavAidType.SDF,
            NavAidType.VOR,
            NavAidType.VORTAC,
            NavAidType.VOR_DME);

    public static String getFinalType(MapPoint mapPoint) {
        return switch (mapPoint.getMapPointType()) {
            case FIX -> MapPointType.FIX.toString();
            case INTERSECTION -> MapPointType.INTERSECTION.toString();
            case LANDING_ZONE_START -> mapPoint.getMapPointType().toString();
            case LANDING_ZONE_END -> mapPoint.getMapPointType().toString();
            case LANDING_ZONE_HELIPAD -> mapPoint.getMapPointType().toString();
            case NAV_AID -> ((NavAid) mapPoint).getNavAidType().toString();
            case PORT -> ((Port) mapPoint).getPortType().toString();
            case SID_WAYPOINT -> mapPoint.getMapPointType().toString();
            case SID_TRANSITION_WAYPOINT -> mapPoint.getMapPointType().toString();
            case SID_RUNWAY_TRANSITION -> mapPoint.getMapPointType().toString();
            case STAR_WAYPOINT -> mapPoint.getMapPointType().toString();
            case STAR_TRANSITION_WAYPOINT -> mapPoint.getMapPointType().toString();
            case STAR_RUNWAY_TRANSITION -> mapPoint.getMapPointType().toString();
            case APPROACH_WAYPOINT -> mapPoint.getMapPointType().toString();
            case APPROACH_TRANSITION_WAYPOINT -> mapPoint.getMapPointType().toString();
            case CUSTOM_POINT -> mapPoint.getMapPointType().toString();
            default -> null;
        };
    }

    public static String generateMarkerText(MapPoint mapPoint) {
        StringBuilder builder = new StringBuilder();

        builder.append(mapPoint.getId() + " <br>");
        builder.append("---------- <br>");

        switch (mapPoint.getMapPointType()) {
            case FIX:
                builder.append("Type: " + mapPoint.getMapPointType().toString());
                break;
            case CUSTOM_POINT:
                builder.append("Type: " + mapPoint.getMapPointType().toString());
                break;
            case INTERSECTION:
                builder.append("Type: " + mapPoint.getMapPointType().toString());
                break;
            case LANDING_ZONE_START:
                builder.append("Type: " + mapPoint.getMapPointType() + " <br>");
                break;
            case LANDING_ZONE_END:
                builder.append("Type: " + mapPoint.getMapPointType() + " <br>");
                break;
            case LANDING_ZONE_HELIPAD:
                builder.append("Type: " + mapPoint.getMapPointType() + " <br>");
                break;
            case NAV_AID:
                builder.append(generateNavAidText((NavAid) mapPoint));
                break;
            case PORT:
                builder.append(generatePortText((Port) mapPoint));
                break;
            case SID_TRANSITION_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case SID_RUNWAY_TRANSITION:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case SID_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case APPROACH_TRANSITION_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case APPROACH_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case STAR_TRANSITION_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case STAR_RUNWAY_TRANSITION:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            case STAR_WAYPOINT:
                builder.append(generateProcedureWaypointText((ProcedureWaypoint) mapPoint));
                break;
            default:
                break;
        }

        return builder.toString();
    }

    private static String generateProcedureWaypointText(ProcedureWaypoint wp) {
        StringBuilder builder = new StringBuilder();

        builder.append("Name: " + wp.getName() + " <br>");
        builder.append("Type: " + wp.getType().toString() + " <br>");
        builder.append("Speed: " + Integer.toString(wp.getSpeed()) + " <br>");
        builder.append("Altitude: " + Integer.toString(wp.getAltitude()) + " <br>");
        builder.append("Altitude consuetude: " + wp.getAltitudeConsuetude() + " <br>");
        builder.append("Altitude restriction: " + wp.getAltitudeRestriction().toString() + " <br>");
        if (wp.getFlytype() != null)
            builder.append("Fly type: " + wp.getFlytype().toString() + " <br>");
        if (wp.getHeadingCourse() != null)
            builder.append("Heading course: " + wp.getHeadingCourse().toString() + " <br>");
        if (wp.getHeadingCourseValue() != null)
            builder.append("Heading course value: " + Integer.toString(wp.getHeadingCourseValue()) + " <br>");
        if (wp.getRadialToIntercept() != null)
            builder.append("Radial to intercept: " + wp.getRadialToIntercept() + " <br>");
        if (wp.getDmeToIntercept() != null)
            builder.append("Dme to intercept: " + Double.toString(wp.getDmeToIntercept()) + " <br>");
        if (wp.getSpecialTurn() != null)
            builder.append("Special turn: " + wp.getSpecialTurn().toString() + " <br>");
        if (wp.getHldRadOrInbd() != null)
            builder.append("Hdl radial or inbound: " + wp.getHldRadOrInbd().toString() + " <br>");
        if (wp.getHldRadValue() != null)
            builder.append("Hld radial value: " + Integer.toString(wp.getHldRadValue()) + " <br>");
        if (wp.getHldTurn() != null)
            builder.append("Hld turn: " + wp.getHldTurn().toString() + " <br>");
        if (wp.getHldTimeOrDist() != null)
            builder.append("Hld time or distance: " + wp.getHldTimeOrDist().toString() + " <br>");
        if (wp.getHldTdValue() != null)
            builder.append("Hld time or distance value: " + Double.toString(wp.getHldTdValue()) + " <br>");

        return builder.toString();
    }

    private static String generateNavAidText(NavAid aid) {
        StringBuilder builder = new StringBuilder();

        builder.append("Type: " + aid.getNavAidType().toString() + " <br>");
        builder.append("Elevation: " + aid.getElevation() + " ft <br>");
        switch (aid.getNavAidType()) {
            case DME:
                Dme dme = (Dme) aid;
                builder.append("Frequency: " + dme.getFrequency() + " <br>");
                builder.append("Min range: " + dme.getMinimumRange() + " nm <br>");
                builder.append("Bias: " + String.format("%.2f", dme.getBias()) + " <br>");
                builder.append("Dme type: " + dme.getType().toString() + " <br>");
                // if (dme.getAssociatedWith() != null)
                // builder.append("Associated with: " + dme.getAssociatedWith().toString());
                break;
            case GLIDESLOPE:
                Glideslope slope = (Glideslope) aid;
                builder.append("Frequency: " + slope.getFrequency() + " <br>");
                builder.append("Range: " + slope.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(slope.getBearing()));
                break;
            case ILS_CAT_I:
                Localizer loc_1 = (Localizer) aid;
                builder.append("Frequency: " + loc_1.getFrequency() + " <br>");
                builder.append("Range: " + loc_1.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(loc_1.getBearing()) + " <br>");
                // builder.append("Associated with: " + loc_1.getDme().getId());
                break;
            case ILS_CAT_II:
                Localizer loc_2 = (Localizer) aid;
                builder.append("Frequency: " + loc_2.getFrequency() + " <br>");
                builder.append("Range: " + loc_2.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(loc_2.getBearing()) + " <br>");
                // builder.append("Associated with: " + loc_2.getDme().getId());
                break;
            case ILS_CAT_III:
                Localizer loc_3 = (Localizer) aid;
                builder.append("Frequency: " + loc_3.getFrequency() + " <br>");
                builder.append("Range: " + loc_3.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(loc_3.getBearing()) + " <br>");
                // builder.append("Associated with: " + loc_3.getDme().getId());
                break;
            case LDA:
                Localizer lda = (Localizer) aid;
                builder.append("Frequency: " + lda.getFrequency() + " <br>");
                builder.append("Range: " + lda.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(lda.getBearing()) + " <br>");
                break;
            case LOC:
                Localizer loc = (Localizer) aid;
                builder.append("Frequency: " + loc.getFrequency() + " <br>");
                builder.append("Range: " + loc.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(loc.getBearing()) + " <br>");
                break;
            case MARKER_BEACON_IM:
                MarkerBeacon beaconIM = (MarkerBeacon) aid;
                builder.append("Bearing: " + Math.round(beaconIM.getBearing()));
                break;
            case MARKER_BEACON_MM:
                MarkerBeacon beaconMM = (MarkerBeacon) aid;
                builder.append("Bearing: " + Math.round(beaconMM.getBearing()));
                break;
            case MARKER_BEACON_OM:
                MarkerBeacon beaconOM = (MarkerBeacon) aid;
                builder.append("Bearing: " + Math.round(beaconOM.getBearing()));
                break;
            case NDB:
                Ndb ndb = (Ndb) aid;
                builder.append("Frequency: " + ndb.getFrequency() + " <br>");
                builder.append("Range: " + ndb.getRange() + " nm");
                break;
            case NDB_DME:
                NdbDme ndb_dme = (NdbDme) aid;
                builder.append("Frequency:" + ndb_dme.getFrequency() + " <br>");
                builder.append("Range: " + ndb_dme.getRange() + " nm <br>");
                // builder.append("Associated with: " + ndb_dme.getDme().getId());
                break;
            case SDF:
                Localizer sdf = (Localizer) aid;
                builder.append("Frequency: " + sdf.getFrequency() + " <br>");
                builder.append("Range: " + sdf.getRange() + " nm <br>");
                builder.append("Bearing: " + Math.round(sdf.getBearing()) + " <br>");
                break;
            case VOR:
                Vor vor = (Vor) aid;
                builder.append("Frequency: " + vor.getFrequency() + " <br>");
                builder.append("Range: " + vor.getRange() + " nm <br>");
                builder.append("Mag variation: " + Math.round(vor.getMagneticVariation()));
                break;
            case VORTAC:
                VorTac vorTac = (VorTac) aid;
                builder.append("Frequency: " + vorTac.getFrequency() + " <br>");
                builder.append("Range: " + vorTac.getRange() + " nm <br>");
                builder.append("Mag variation: " + Math.round(vorTac.getMagneticVariation()) + " <br>");
                // builder.append("Associated with: " + vorTac.getDme().getId());
                break;
            case VOR_DME:
                VorDme vorDme = (VorDme) aid;
                builder.append("Frequency: " + vorDme.getFrequency() + " <br>");
                builder.append("Range: " + vorDme.getRange() + " nm <br>");
                builder.append("Mag variation: " + Math.round(vorDme.getMagneticVariation()) + " <br>");
                // builder.append("Associated with: " + vorDme.getDme().getId());
                break;
        }

        return builder.toString();
    }

    private static String generatePortText(Port port) {
        StringBuilder builder = new StringBuilder();

        builder.append("Name: " + port.getName() + " <br>");
        builder.append("Type: " + port.getPortType().toString() + " <br>");
        builder.append("Elevation: " + port.getElevation() + " ft <br>");
        if (port.getRadioStationList() != null && !port.getRadioStationList().isEmpty()) {
            builder.append("Radio stations: <br>");
            port.getRadioStationList().forEach(station -> builder.append("-> " + station.getDenomination() + " ("
                    + station.getFrequency() + ") <br>"));
        }
        if (port.getLandRnwList() != null && !port.getLandRnwList().isEmpty()) {
            builder.append("---------- <br>");
            builder.append("Land runways: <br>");
            port.getLandRnwList().forEach(rnw -> {
                long bearing = Math.round(EarthMath.bearing(rnw.getStartCoordinates(), rnw.getEndCoordinates()));
                builder.append("-> " + rnw.getDesignation() + " (" + bearing + "°)" + " <br>");
                if (rnw.getNavAidList() != null) {
                    rnw.getNavAidList().stream()
                            .filter(navAid -> runwayNavAidTypeAllowed.contains(navAid.getNavAidType()))
                            .forEach(navAid -> builder.append(generateNavAidText(navAid)));
                }
            });
        }
        if (port.getWaterRnwlist() != null && !port.getWaterRnwlist().isEmpty()) {
            builder.append("---------- <br>");
            builder.append("Water runways: <br>");
            port.getWaterRnwlist().forEach(rnw -> {
                long bearing = Math.round(EarthMath.bearing(rnw.getStartCoordinates(), rnw.getEndCoordinates()));
                builder.append("-> " + rnw.getDesignation() + " (" + bearing + "°)" + " <br>");
            });
        }
        if (port.getHelipadList() != null && !port.getHelipadList().isEmpty()) {
            builder.append("---------- <br>");
            builder.append("Helipads: <br>");
            port.getHelipadList().forEach(
                    pad -> builder.append("-> " + pad.getDesignation() + " (" + pad.getTrueHeading() + "°) <br>"));
        }

        return builder.toString();
    }

}
