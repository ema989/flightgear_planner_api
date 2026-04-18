package com.example.flightgear_planner_api.flightplan;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.NavAid.NavAidType;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.dto.FlightplanDTO;
import com.example.flightgear_planner_api.dto.WaypointDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.EarthMath;
import com.example.flightgear_planner_api.utilities.TSAGeoMag;

public class Flightplan {

    private String name;
    private String description;
    private String comments;
    private String from;
    private String fromLndZone;
    private String to;
    private String toLndZone;
    private String sid;
    private String sidTransition;
    private String star;
    private String starTransition;
    private String approach;
    private String approachTransition;
    private List<Waypoint> waypointList;

    private Flightplan(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.comments = builder.comments;
        this.from = builder.from;
        this.fromLndZone = builder.fromLndZone;
        this.to = builder.to;
        this.toLndZone = builder.toLndZone;
        this.sid = builder.sid;
        this.sidTransition = builder.sidTransition;
        this.star = builder.star;
        this.starTransition = builder.starTransition;
        this.approach = builder.approach;
        this.approachTransition = builder.approachTransition;
        this.waypointList = builder.waypointList;
    }

    public Optional<String> getName() {
        return Optional.ofNullable(name);
    }

    public Optional<String> getDescription() {
        return Optional.ofNullable(description);
    }

    public Optional<String> getComments() {
        return Optional.ofNullable(comments);
    }

    public String getFrom() {
        return from;
    }

    public Optional<String> getFromLndZone() {
        return Optional.ofNullable(fromLndZone);
    }

    public String getTo() {
        return to;
    }

    public Optional<String> getToLndZone() {
        return Optional.ofNullable(toLndZone);
    }

    public Optional<String> getSid() {
        return Optional.ofNullable(sid);
    }

    public Optional<String> getSidTransition() {
        return Optional.ofNullable(sidTransition);
    }

    public Optional<String> getStar() {
        return Optional.ofNullable(star);
    }

    public Optional<String> getStarTransition() {
        return Optional.ofNullable(starTransition);
    }

    public Optional<String> getApproach() {
        return Optional.ofNullable(approach);
    }

    public Optional<String> getApproachTransition() {
        return Optional.ofNullable(approachTransition);
    }

    public List<Waypoint> getWaypointList() {
        return waypointList;
    }

    public static class Builder {

        private String name;
        private String description;
        private String comments;
        private String from;
        private String fromLndZone;
        private String to;
        private String toLndZone;
        private String sid;
        private String sidTransition;
        private String star;
        private String starTransition;
        private String approach;
        private String approachTransition;
        private List<Waypoint> waypointList;

        public Builder name(String name) {
            this.name = (name != null && name.isBlank()) ? null : name;
            return this;
        }

        public Builder description(String description) {
            this.description = (description != null && description.isBlank()) ? null : description;
            return this;
        }

        public Builder comments(String comments) {
            this.comments = (comments != null && comments.isBlank()) ? null : comments;
            return this;
        }

        public Builder from(String from) {
            Objects.requireNonNull(from, "from can't be null");
            if (from.isBlank())
                throw new IllegalArgumentException("from can't be empty");
            this.from = from;
            return this;
        }

        public Builder fromLndZone(String lndZone) {
            this.fromLndZone = (lndZone != null && lndZone.isBlank()) ? null : lndZone;
            return this;
        }

        public Builder to(String to) {
            Objects.requireNonNull(to, "to can't be null");
            if (to.isBlank())
                throw new IllegalArgumentException("to can't be empty");
            this.to = to;
            return this;
        }

        public Builder toLndZone(String lndZone) {
            this.toLndZone = (lndZone != null && lndZone.isBlank()) ? null : lndZone;
            return this;
        }

        public Builder sid(String sid) {
            this.sid = (sid != null && sid.isBlank()) ? null : sid;
            return this;
        }

        public Builder sidTransition(String sidTransition) {
            this.sidTransition = (sidTransition != null && sidTransition.isBlank()) ? null : sidTransition;
            return this;
        }

        public Builder star(String star) {
            this.star = (star != null && star.isBlank()) ? null : star;
            return this;
        }

        public Builder starTransition(String starTransition) {
            this.starTransition = (starTransition != null && starTransition.isBlank()) ? null : starTransition;
            return this;
        }

        public Builder approach(String approach) {
            this.approach = (approach != null && approach.isBlank()) ? null : approach;
            return this;
        }

        public Builder approachTransition(String approachTransition) {
            this.approachTransition = (approachTransition != null && approachTransition.isBlank()) ? null
                    : approachTransition;
            return this;
        }

        public Builder waypoints(List<Waypoint> waypoints) {
            Objects.requireNonNull(waypoints, "waypoints can't be null");
            if (waypoints.isEmpty())
                throw new IllegalArgumentException("waypoints can't be empty");
            this.waypointList = waypoints;
            return this;
        }

        public Builder mapPoints(AirDataManager dataManager, List<MapPoint> points) {
            Objects.requireNonNull(points, "points can't be null");
            if (points.isEmpty())
                throw new IllegalArgumentException("points can't be empty");
            this.waypointList = FlightplanUtils.createWaypointList(dataManager, points);
            return this;
        }

        public Flightplan build() {
            return new Flightplan(this);
        }

    }

    public static final class FlightplanUtils {

        private static final List<MapPointType> procedureTypeCheckArray = Arrays.asList(
                MapPointType.SID_WAYPOINT,
                MapPointType.SID_TRANSITION_WAYPOINT,
                MapPointType.SID_RUNWAY_TRANSITION,
                MapPointType.STAR_WAYPOINT,
                MapPointType.STAR_TRANSITION_WAYPOINT,
                MapPointType.STAR_RUNWAY_TRANSITION,
                MapPointType.APPROACH_WAYPOINT,
                MapPointType.APPROACH_TRANSITION_WAYPOINT);

        private static void setAltitudeConstraints(List<Waypoint> waypointList) {
            waypointList.forEach(wp -> {
                if (!procedureTypeCheckArray.contains(wp.getPoint().getMapPointType()))
                    return;
                ProcedureWaypoint pWp = (ProcedureWaypoint) wp.getPoint();
                wp.setAltitudeRestriction(pWp.getAltitude());
                wp.setRestrictionType(pWp.getAltitudeRestriction());
            });
        }

        private static void rebuildWaypointList(AirDataManager dataManager, List<Waypoint> waypointList) {
            TSAGeoMag geoMag = new TSAGeoMag();

            for (int i = 1; i < waypointList.size(); i++) {
                MapPoint startPoint = waypointList.get(i - 1).getPoint();
                MapPoint endpoint = waypointList.get(i).getPoint();
                double distance = EarthMath.distVincentyNm(startPoint.getCoordinates(), endpoint.getCoordinates());
                double bearing = EarthMath.bearing(startPoint.getCoordinates(), endpoint.getCoordinates());
                double magneticDeclination = geoMag.getDeclination(
                        endpoint.getCoordinates().getLatitude(),
                        endpoint.getCoordinates().getLongitude());
                Optional<String> airwayResult = dataManager.getAirway(startPoint, endpoint);
                String airway;
                Waypoint currPoint;

                if (airwayResult.isPresent())
                    airway = airwayResult.get();
                else
                    airway = null;

                currPoint = waypointList.get(i);
                currPoint.setDistance(distance);
                currPoint.setBearing((int) Math.round(bearing));
                currPoint.setMagneticDeclination((int) Math.round(magneticDeclination));
                currPoint.setAirway(airway);
            }
            setAltitudeConstraints(waypointList);
        }

        public static List<Waypoint> createWaypointList(AirDataManager dataManager, List<MapPoint> pointList) {
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(pointList, "pointList can't be null");

            List<Waypoint> wpList = new ArrayList<>();
            TSAGeoMag geoMag = new TSAGeoMag();

            wpList.add(new Waypoint(pointList.get(0), 0d, 0,
                    (int) Math.round(geoMag.getDeclination(pointList.get(0).getCoordinates().getLatitude(),
                            pointList.get(0).getCoordinates().getLongitude())),
                    null));
            for (int i = 1; i < pointList.size(); i++) {
                MapPoint startPoint = pointList.get(i - 1);
                MapPoint endpoint = pointList.get(i);
                double distance = EarthMath.distVincentyNm(startPoint.getCoordinates(), endpoint.getCoordinates());
                double bearing = EarthMath.bearing(startPoint.getCoordinates(), endpoint.getCoordinates());
                double magneticDeclination = geoMag.getDeclination(endpoint.getCoordinates().getLatitude(),
                        endpoint.getCoordinates().getLongitude());
                Optional<String> airwayResult = dataManager.getAirway(startPoint, endpoint);
                String airway;

                if (airwayResult.isPresent())
                    airway = airwayResult.get();
                else
                    airway = null;

                wpList.add(
                        new Waypoint(pointList.get(i), distance, (int) Math.round(bearing),
                                (int) Math.round(magneticDeclination), airway));
            }

            return wpList;
        }

        public static void removeIntersections(AirDataManager dataManager, Flightplan flightplan) {
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            flightplan.waypointList.removeIf(wp -> wp.getPoint().getMapPointType().equals(MapPointType.INTERSECTION));

            rebuildWaypointList(dataManager, flightplan.waypointList);
        }

        public static void removeFixs(AirDataManager dataManager, Flightplan flightplan) {
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            flightplan.waypointList.removeIf(wp -> wp.getPoint().getMapPointType().equals(MapPointType.FIX));

            rebuildWaypointList(dataManager, flightplan.waypointList);
        }

        public static void removeNdbs(AirDataManager dataManager, Flightplan flightplan) {
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            flightplan.waypointList.removeIf(wp -> {
                if (wp.getPoint().getMapPointType().equals(MapPointType.NAV_AID)) {
                    NavAid navaid = (NavAid) wp.getPoint();
                    NavAidType type = navaid.getNavAidType();

                    if (type.equals(NavAidType.NDB) || type.equals(NavAidType.NDB_DME))
                        return true;
                }
                return false;
            });

            rebuildWaypointList(dataManager, flightplan.waypointList);
        }

        public static void addWaypoint(MapPoint mapPoint, int index, AirDataManager dataManager,
                Flightplan flightplan) {
            Objects.requireNonNull(mapPoint, "point can't be null");
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            if (index < 1 || index >= (flightplan.waypointList.size() - 1))
                return;

            flightplan.waypointList.add(index, new Waypoint(mapPoint));
            rebuildWaypointList(dataManager, flightplan.waypointList);
        }

        public static void removeWaypoint(int index, Flightplan flightplan, AirDataManager dataManager) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            Objects.requireNonNull(dataManager, "dataManager can't be null");

            if (index < 1 || index >= (flightplan.waypointList.size() - 1))
                return;

            rebuildWaypointList(dataManager, flightplan.waypointList);
        }

        public static void setCruiseProfile(Flightplan flightplan, AirDataManager dataManager, int cruiseSpeedTas,
                int cruiseAltitudeFt, int climbRatio, int descendRatio) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            Objects.requireNonNull(dataManager, "dataManager can't be null");

            List<Waypoint> waypointList = flightplan.waypointList;
            Waypoint currPoint;
            Waypoint prevPoint;
            double time_in_min;
            double currAltitude = Double.NaN;

            if (climbRatio > 0) {
                // Climb
                for (int i = 0; i < waypointList.size(); i++) {
                    currPoint = waypointList.get(i);

                    // LandingZone
                    if (currPoint.getPoint().getMapPointType().equals(MapPointType.PORT) ||
                            currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_START) ||
                            currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_END) ||
                            currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_HELIPAD)) {
                        if (i < 2) {
                            currAltitude = dataManager.getPort(flightplan.from).get().getElevation();
                            currPoint.setAltitude((int) Math.round(currAltitude));
                        } else {
                            currAltitude = dataManager.getPort(flightplan.to).get().getElevation();
                            currPoint.setAltitude((int) Math.round(currAltitude));
                        }
                        continue;
                    }

                    // Climb and cruise
                    if (currAltitude < cruiseAltitudeFt) {
                        time_in_min = switch (currPoint.getPoint().getMapPointType()) {
                            case SID_RUNWAY_TRANSITION -> (currPoint.getDistance() / (cruiseSpeedTas * 0.45)) * 60;
                            case SID_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
                            case SID_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.60)) * 60;
                            default -> (currPoint.getDistance() / (cruiseSpeedTas * 0.75)) * 60;
                        };
                        currAltitude = currAltitude + climbRatio * time_in_min;
                        if (currAltitude >= cruiseAltitudeFt)
                            currAltitude = cruiseAltitudeFt;
                    }
                    currPoint.setAltitude((int) Math.round(currAltitude));
                }
            } else
                waypointList.forEach(point -> point.setAltitude(cruiseAltitudeFt));

            if (descendRatio > 0) {
                // Descend
                for (int i = waypointList.size() - 1; i >= 1; i--) {
                    currPoint = waypointList.get(i);
                    prevPoint = waypointList.get(i - 1);
                    currAltitude = currPoint.getAltitude();

                    if (prevPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_START))
                        continue;

                    time_in_min = switch (currPoint.getPoint().getMapPointType()) {
                        case STAR_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.75)) * 60;
                        case STAR_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
                        case STAR_RUNWAY_TRANSITION -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
                        case APPROACH_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.55)) * 60;
                        case APPROACH_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.55)) * 60;
                        default -> (currPoint.getDistance() / (cruiseSpeedTas * 0.85)) * 60;
                    };
                    currAltitude = currAltitude + descendRatio * time_in_min;
                    if (currAltitude > prevPoint.getAltitude() || currAltitude > cruiseAltitudeFt)
                        break;
                    prevPoint.setAltitude((int) Math.round(currAltitude));
                }
            }
        }

        public static double getCruiseLength(Flightplan flightplan) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            return flightplan.waypointList.stream().mapToDouble(Waypoint::getDistance).sum();
        }

        public static double getCruiseTime(Flightplan flightplan, int cruiseSpeedTas, int cruiseAltitudeFt,
                int climbRatio,
                int descendRatio) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            double cruiseLen = getCruiseLength(flightplan);
            double climbTime = climbRatio == 0d ? 0d : (double) cruiseAltitudeFt / (double) climbRatio / 60d;
            double descendTime = descendRatio == 0 ? 0 : ((double) cruiseAltitudeFt / (double) descendRatio / 60d);
            double climbLength = (double) cruiseSpeedTas * climbTime;
            double descendLength = (double) cruiseSpeedTas * descendTime;
            double cruiseLength = cruiseLen - climbLength - descendLength;

            return cruiseLength / cruiseSpeedTas;
        }

        public static FlightplanDTO toDTO(Flightplan flightplan, int cruiseSpeedTas, int cruiseAltitudeFt,
                int climbRatio, int descendRatio) throws ParserConfigurationException,
                TransformerException {
            double length = getCruiseLength(flightplan);
            double estTime = getCruiseTime(flightplan, cruiseSpeedTas, cruiseAltitudeFt,
                    climbRatio, descendRatio);
            List<WaypointDTO> wpList = flightplan.waypointList.stream().map(Waypoint::toDTO).toList();
            String base64Xml = Base64.getEncoder().encodeToString(getXml(flightplan).getBytes(StandardCharsets.UTF_8));

            return new FlightplanDTO(
                    flightplan.from,
                    flightplan.fromLndZone == null || flightplan.fromLndZone.isBlank() ? null : flightplan.fromLndZone,
                    flightplan.to,
                    flightplan.toLndZone == null || flightplan.toLndZone.isBlank() ? null : flightplan.toLndZone,
                    flightplan.sid == null || flightplan.sid.isBlank() ? null : flightplan.sid,
                    flightplan.sidTransition == null || flightplan.sidTransition.isBlank() ? null
                            : flightplan.sidTransition,
                    flightplan.star == null || flightplan.star.isBlank() ? null : flightplan.star,
                    flightplan.starTransition == null || flightplan.starTransition.isBlank() ? null
                            : flightplan.starTransition,
                    flightplan.approach == null || flightplan.approach.isBlank() ? null : flightplan.approach,
                    flightplan.approachTransition == null || flightplan.approachTransition.isBlank() ? null
                            : flightplan.approachTransition,
                    cruiseAltitudeFt == 0 ? null : cruiseAltitudeFt,
                    cruiseSpeedTas == 0 ? null : cruiseSpeedTas,
                    climbRatio == 0 ? null : climbRatio,
                    descendRatio == 0 ? null : descendRatio,
                    length == 0 ? null : length,
                    estTime == 0 ? null : estTime,
                    wpList,
                    base64Xml == null || base64Xml.isBlank() ? null : base64Xml);
        }

        /******************************
         * XML SEREALIZZATION SECTION *
         ******************************/

        public static String getXml(Flightplan flightplan)
                throws ParserConfigurationException, TransformerException {
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.newDocument();

            // Root
            Element root = doc.createElement("PropertyList");
            doc.appendChild(root);
            {
                // Version
                Element version = doc.createElement("version");
                version.setAttribute("type", "int");
                version.setTextContent("2");
                root.appendChild(version);

                // Departure
                Element departure = doc.createElement("departure");
                root.appendChild(departure);
                {
                    Element depAirport = doc.createElement("airport");
                    depAirport.setAttribute("type", "string");
                    depAirport.setTextContent(flightplan.from);
                    departure.appendChild(depAirport);

                    Element sid = doc.createElement("sid");
                    sid.setAttribute("type", "string");
                    sid.setTextContent(flightplan.sid == null ? "(none)" : flightplan.sid);
                    departure.appendChild(sid);

                    Element sidTransition = doc.createElement("transition");
                    sidTransition.setAttribute("type", "string");
                    sidTransition
                            .setTextContent(flightplan.sidTransition == null ? "(none)" : flightplan.sidTransition);
                    departure.appendChild(sidTransition);

                    Element depRnw = doc.createElement("runway");
                    depRnw.setAttribute("type", "string");
                    depRnw.setTextContent(flightplan.fromLndZone);
                    departure.appendChild(depRnw);
                }

                // Destination
                Element destination = doc.createElement("destination");
                root.appendChild(destination);
                {
                    Element arrAirport = doc.createElement("airport");
                    arrAirport.setAttribute("type", "string");
                    arrAirport.setTextContent(flightplan.to);
                    destination.appendChild(arrAirport);

                    Element star = doc.createElement("star");
                    star.setAttribute("type", "string");
                    star.setTextContent(flightplan.star == null ? "(none)" : flightplan.star);
                    destination.appendChild(star);

                    Element starTransition = doc.createElement("transition");
                    starTransition.setAttribute("type", "string");
                    starTransition
                            .setTextContent(flightplan.starTransition == null ? "(none)" : flightplan.starTransition);
                    destination.appendChild(starTransition);

                    Element arrRnw = doc.createElement("runway");
                    arrRnw.setAttribute("type", "string");
                    arrRnw.setTextContent(flightplan.toLndZone);
                    destination.appendChild(arrRnw);
                }

                // Route
                Element route = doc.createElement("route");
                root.appendChild(route);
                {
                    // Departure wp
                    Element wp = doc.createElement("wp");
                    route.appendChild(wp);
                    {
                        Element type = doc.createElement("type");
                        type.setAttribute("type", "string");
                        type.setTextContent("runway");
                        wp.appendChild(type);

                        Element wpDeparture = doc.createElement("departure");
                        wpDeparture.setAttribute("type", "bool");
                        wpDeparture.setTextContent("true");
                        wp.appendChild(wpDeparture);

                        Element ident = doc.createElement("ident");
                        ident.setAttribute("type", "string");
                        ident.setTextContent(flightplan.fromLndZone);
                        wp.appendChild(ident);

                        Element icao = doc.createElement("icao");
                        icao.setAttribute("type", "string");
                        icao.setTextContent(flightplan.from);
                        wp.appendChild(icao);
                    }

                    AtomicInteger index = new AtomicInteger(1);
                    flightplan.waypointList.forEach(currWp -> {
                        currWp.getWaypointAsXmlElement(doc).ifPresent(element -> {
                            element.setAttribute("n", Integer.toString(index.getAndIncrement()));
                            route.appendChild(element);
                        });
                    });

                    Element arriveWp = doc.createElement("wp");
                    arriveWp.setAttribute("n", Integer.toString(index.get()));
                    route.appendChild(arriveWp);
                    {
                        Element type = doc.createElement("type");
                        type.setAttribute("type", "string");
                        type.setTextContent("runway");
                        arriveWp.appendChild(type);

                        Element wpDeparture = doc.createElement("arrival");
                        wpDeparture.setAttribute("type", "bool");
                        wpDeparture.setTextContent("true");
                        arriveWp.appendChild(wpDeparture);

                        Element ident = doc.createElement("ident");
                        ident.setAttribute("type", "string");
                        ident.setTextContent(flightplan.toLndZone);
                        arriveWp.appendChild(ident);

                        Element icao = doc.createElement("icao");
                        icao.setAttribute("type", "string");
                        icao.setTextContent(flightplan.to);
                        arriveWp.appendChild(icao);
                    }
                }
            }

            TransformerFactory tf = TransformerFactory.newInstance();
            Transformer transformer = tf.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.METHOD, "xml");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

            DOMSource source = new DOMSource(doc);
            StringWriter writer = new StringWriter();
            StreamResult result = new StreamResult(writer);
            transformer.transform(source, result);

            return writer.toString();
        }

    }

}
