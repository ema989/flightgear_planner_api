package com.example.flightgear_planner_api.flightplan;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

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

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.CustomMapPoint;
import com.example.flightgear_planner_api.air_data.entities.Helipad;
import com.example.flightgear_planner_api.air_data.entities.LandRunway;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.entities.Procedure.RunwayTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach.ApproachTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint.Type;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid.SidTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star.StarTransition;
import com.example.flightgear_planner_api.air_data.entities.WaterRunway;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.dto.FlightplanDTO;
import com.example.flightgear_planner_api.dto.WaypointDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.EarthMath;
import com.example.flightgear_planner_api.utilities.NavCalculator;
import com.example.flightgear_planner_api.utilities.ProcedureGeometry;
import com.example.flightgear_planner_api.utilities.NavCalculator.PathAlgorithm;
import com.example.flightgear_planner_api.utilities.TSAGeoMag;

public class Flightplan {

    private static final List<Type> procedureWaypointTypes = List.of(
            Type.NORMAL,
            Type.RUNWAY,
            Type.INTERCEPT,
            Type.VOR_RADIAL_INTERCEPT,
            Type.DME_INTERCEPT);
    private static final List<Type> interceptWaypointTypes = List.of(
            Type.INTERCEPT,
            Type.VOR_RADIAL_INTERCEPT,
            Type.DME_INTERCEPT);
    private static final List<MapPointType> procedureMapPointTypes = List.of(
            MapPointType.SID_WAYPOINT,
            MapPointType.SID_TRANSITION_WAYPOINT,
            MapPointType.SID_RUNWAY_TRANSITION,
            MapPointType.STAR_WAYPOINT,
            MapPointType.STAR_TRANSITION_WAYPOINT,
            MapPointType.STAR_RUNWAY_TRANSITION,
            MapPointType.APPROACH_WAYPOINT,
            MapPointType.APPROACH_TRANSITION_WAYPOINT);
    private static final List<MapPointType> portOrLndzPointTypes = List.of(
            MapPointType.PORT,
            MapPointType.LANDING_ZONE_START,
            MapPointType.LANDING_ZONE_END,
            MapPointType.LANDING_ZONE_HELIPAD);

    private long planId;
    private String from;
    private String fromLndZone;
    private String to;
    private String toLndZone;
    private String sidTransitionRunway;
    private String sid;
    private String sidTransition;
    private String starTransition;
    private String star;
    private String starTransitionRunway;
    private String approachTransition;
    private String approach;
    private List<Waypoint> departureList;
    private List<Waypoint> routeList;
    private List<Waypoint> arriveList;
    private int cruiseSpeedTas;
    private int cruiseAltitudeFt;
    private int climbRatio;
    private int descendRatio;

    private Flightplan(
            String from,
            String fromLndZone,
            String to,
            String toLndZone,
            String sidRunwayTransition,
            String sid,
            String sidTransition,
            String starTransition,
            String star,
            String starRunwayTransition,
            String approachTransition,
            String approach,
            List<Waypoint> departureList,
            List<Waypoint> routeList,
            List<Waypoint> arriveList) {
        this.from = from;
        this.fromLndZone = fromLndZone;
        this.to = to;
        this.toLndZone = toLndZone;
        this.sidTransitionRunway = sidRunwayTransition;
        this.sid = sid;
        this.starTransition = sidTransition;
        this.approachTransition = approachTransition;
        this.approach = approach;
        this.departureList = departureList;
        this.routeList = routeList;
        this.arriveList = arriveList;
    }

    public long getPlanId() {
        return planId;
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

    public String getSidTransitionRunway() {
        return sidTransitionRunway;
    }

    public Optional<String> getSid() {
        return Optional.ofNullable(sid);
    }

    public Optional<String> getSidTransition() {
        return Optional.ofNullable(sidTransition);
    }

    public Optional<String> getStarTransition() {
        return Optional.ofNullable(starTransition);
    }

    public String getStar() {
        return star;
    }

    public Optional<String> getStarTransitionRunway() {
        return Optional.ofNullable(starTransitionRunway);
    }

    public Optional<String> getApproachTransition() {
        return Optional.ofNullable(approachTransition);
    }

    public Optional<String> getApproach() {
        return Optional.ofNullable(approach);
    }

    public List<Waypoint> getRouteList() {
        return routeList;
    }

    public int getCruiseSpeedTas() {
        return cruiseSpeedTas;
    }

    public int getCruiseAltitudeFt() {
        return cruiseAltitudeFt;
    }

    public int getClimbRatio() {
        return climbRatio;
    }

    public int getDescendRatio() {
        return descendRatio;
    }

    public static Builder builder(AirDataManager dataManager, NavCalculator navCalculator) {
        return new Builder(dataManager, navCalculator);
    }

    public static class Builder {

        private AirDataManager dataManager;
        private NavCalculator navCalculator;
        private TSAGeoMag geoMag = new TSAGeoMag();

        private Port from;
        private LandingZone fromLndZone;
        private Port to;
        private LandingZone toLndZone;
        private RunwayTransition sidRnwTransition;
        private Sid sid;
        private SidTransition sidTransition;
        private StarTransition starTransition;
        private Star star;
        private RunwayTransition starRnwTransition;
        private Approach approach;
        private ApproachTransition approachTransition;
        private AirwaySegmentType airwayType;
        private PathAlgorithm pathAlgorithm;
        private List<MapPoint> reservedPoints;

        public Builder(AirDataManager dataManager, NavCalculator navCalculator) {
            this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
            this.navCalculator = Objects.requireNonNull(navCalculator, "navClaculator can't be null");
        }

        public Builder from(Port from) {
            Objects.requireNonNull(from, "from port can't be null");
            this.from = from;
            return this;
        }

        public Builder addFromLndZone(LandingZone lndZone) {
            this.fromLndZone = lndZone;
            return this;
        }

        public Builder to(Port to) {
            Objects.requireNonNull(to, "to port can't be null");
            this.to = to;
            return this;
        }

        public Builder addToLndZone(LandingZone lndZone) {
            this.toLndZone = lndZone;
            return this;
        }

        public Builder addSidRunwayTransition(RunwayTransition sidRunwayTransition) {
            this.sidRnwTransition = sidRunwayTransition;
            return this;
        }

        public Builder addSid(Sid sid) {
            this.sid = sid;
            return this;
        }

        public Builder addSidTransition(SidTransition sidTransition) {
            this.sidTransition = sidTransition;
            return this;
        }

        public Builder addStarTransition(StarTransition starTransition) {
            this.starTransition = starTransition;
            return this;
        }

        public Builder addStar(Star star) {
            this.star = star;
            return this;
        }

        public Builder addStarRunwayTransition(RunwayTransition starRunwayTransition) {
            this.starRnwTransition = starRunwayTransition;
            return this;
        }

        public Builder addApproach(Approach approach) {
            this.approach = approach;
            return this;
        }

        public Builder addApproachTransition(ApproachTransition approachTransition) {
            this.approachTransition = approachTransition;
            return this;
        }

        public Builder setAirwaySegmentType(AirwaySegmentType type) {
            this.airwayType = Objects.requireNonNull(type, "type can't be null");
            return this;
        }

        public Builder setPathAlgorithm(PathAlgorithm algorithm) {
            this.pathAlgorithm = Objects.requireNonNull(algorithm, "algorithm can't be null");
            return this;
        }

        public Builder setReservedPoints(List<MapPoint> reservedPoints) {
            this.reservedPoints = reservedPoints;
            return this;
        }

        public Flightplan build() {
            MapPoint depPoint;
            MapPoint arrPoint;
            List<MapPoint> route;
            RouteResult routeResult;

            checkMinimumProperties();

            depPoint = getDepartureMapPoint();
            arrPoint = getArriveMapPoint();
            route = new ArrayList<>(navCalculator.generateRoute(depPoint, arrPoint, airwayType, pathAlgorithm,
                    reservedPoints == null ? List.of() : reservedPoints));
            if (route.isEmpty())
                return null;
            route.removeFirst();
            route.removeLast();
            routeResult = createWaypointList(route);
            FlightPlanUtils.populateWaypoints(dataManager, Stream
                    .of(routeResult.departure, routeResult.route, routeResult.arrive).flatMap(List::stream).toList());

            return new Flightplan(
                    from.getIcao(),
                    (fromLndZone == null) ? null : fromLndZone.getDesignation(),
                    to.getIcao(),
                    (toLndZone == null) ? null : toLndZone.getDesignation(),
                    (sidRnwTransition == null) ? null : sidRnwTransition.getRunway(),
                    (sid == null) ? null : sid.getName(),
                    (sidTransition == null) ? null : sidTransition.getName(),
                    (starTransition == null) ? null : starTransition.getName(),
                    (star == null) ? null : star.getName(),
                    (starRnwTransition == null) ? null : starRnwTransition.getRunway(),
                    (approachTransition == null) ? null : approachTransition.getName(),
                    (approach == null) ? null : approach.getName(),
                    routeResult.departure,
                    routeResult.route,
                    routeResult.arrive);
        }

        private void checkMinimumProperties() {
            if (from == null)
                throw new MissedPropertyException("from can't be null");
            if (to == null)
                throw new MissedPropertyException("to can't be null");
            if (airwayType == null)
                throw new MissedPropertyException("airwaySegmentType can't be null");
            if (pathAlgorithm == null)
                throw new MissedPropertyException("pathAlgorithm can't be null");
        }

        private MapPoint getDepartureMapPoint() {
            if (sidTransition != null)
                return sidTransition.getWaypointList().getLast();
            if (sid != null)
                return sid.getWaypointList().getLast();
            return from;
        }

        private MapPoint getArriveMapPoint() {
            if (starTransition != null)
                return starTransition.getWaypointList().getFirst();
            if (star != null)
                return star.getWaypointList().getFirst();
            if (starRnwTransition != null)
                return starRnwTransition.getWaypointList().getFirst();
            if (approachTransition != null)
                return approachTransition.getWaypointList().getFirst();
            if (approach != null)
                return approach.getWaypointList().getFirst();
            return to;
        }

        private RouteResult createWaypointList(List<MapPoint> mapPointList) {
            List<Waypoint> routeWaypoints = new ArrayList<>();
            List<Waypoint> depWaypoints = generateDepartureWaypoints();
            List<Waypoint> arrWaypoints = generateArriveWaypoints();

            for (int i = 0; i < mapPointList.size(); i++) {
                if (i == 0) {
                    MapPoint lastDepPoint = depWaypoints.getLast().getPoint();
                    MapPoint firstMidPoint = mapPointList.get(i);
                    if (lastDepPoint.getId().equals(firstMidPoint.getId())
                            && lastDepPoint.getCoordinates().equals(firstMidPoint.getCoordinates()))
                        continue;
                }
                if (i == mapPointList.size() - 1) {
                    MapPoint lastMidPoint = mapPointList.getLast();
                    MapPoint firstArrPoint = arrWaypoints.getFirst().getPoint();
                    if (lastMidPoint.getId().equals(firstArrPoint.getId())
                            && lastMidPoint.getCoordinates().equals(firstArrPoint.getCoordinates()))
                        continue;
                }
                routeWaypoints.add(new Waypoint(mapPointList.get(i)));
            }

            return new RouteResult(depWaypoints, routeWaypoints, arrWaypoints);
        }

        private List<MapPoint> getLandingZonePoints(LandingZone landingZone) {
            List<MapPoint> lnzPoints;

            switch (landingZone.getLandingPointType()) {
                case HELIPAD -> {
                    Helipad helipad = (Helipad) landingZone;
                    lnzPoints = new ArrayList<>(1);
                    lnzPoints.add(
                            new CustomMapPoint(landingZone.getDesignation(), helipad.getCoordinates(),
                                    MapPointType.LANDING_ZONE_HELIPAD));
                }
                case LAND_RUNWAY -> {
                    LandRunway lndRunway = (LandRunway) landingZone;
                    lnzPoints = new ArrayList<>(2);
                    lnzPoints.add(
                            new CustomMapPoint(landingZone.getDesignation() + "-1", lndRunway.getStartCoordinates(),
                                    MapPointType.LANDING_ZONE_START));
                    lnzPoints.add(new CustomMapPoint(landingZone.getDesignation() + "-2", lndRunway.getEndCoordinates(),
                            MapPointType.LANDING_ZONE_END));
                }
                case WATER_RUNWAY -> {
                    WaterRunway wtrRunway = (WaterRunway) landingZone;
                    lnzPoints = new ArrayList<>(2);
                    lnzPoints.add(
                            new CustomMapPoint(landingZone.getDesignation() + "-1", wtrRunway.getStartCoordinates(),
                                    MapPointType.LANDING_ZONE_START));
                    lnzPoints.add(new CustomMapPoint(landingZone.getDesignation() + "-2", wtrRunway.getEndCoordinates(),
                            MapPointType.LANDING_ZONE_END));
                }
                default -> throw new RuntimeException("LandingPointType not valid");
            }

            return lnzPoints;
        }

        private List<Waypoint> generateDepartureWaypoints() {
            List<Waypoint> depTempList = new ArrayList<>();
            List<Waypoint> wpToRemove = new ArrayList<>();

            if (fromLndZone == null) {
                depTempList.add(new Waypoint(from));
                return depTempList;
            }

            depTempList.addAll(
                    getLandingZonePoints(fromLndZone).stream()
                            .map(Waypoint::new)
                            .toList());
            if (sidRnwTransition != null) {
                depTempList.addAll(sidRnwTransition.getWaypointList()
                        .stream()
                        .filter(w -> procedureWaypointTypes.contains(w.getType()))
                        .map(Waypoint::new)
                        .toList());
            }
            if (sid != null) {
                depTempList.addAll(
                        sid.getWaypointList()
                                .stream()
                                .filter(w -> procedureWaypointTypes.contains(w.getType()))
                                .map(Waypoint::new)
                                .toList());
            }
            if (sidTransition != null) {
                depTempList.addAll(
                        sidTransition.getWaypointList()
                                .stream()
                                .filter(w -> procedureWaypointTypes.contains(w.getType()))
                                .map(Waypoint::new)
                                .toList());
            }

            removeDuplicates(depTempList);

            for (int i = 1; i < depTempList.size(); i++) {
                Waypoint prevPoint = depTempList.get(i - 1);
                Waypoint currPoint = depTempList.get(i);
                ProcedureWaypoint currProcWp;

                if (!procedureMapPointTypes.contains(currPoint.getPoint().getMapPointType()))
                    continue;
                currProcWp = (ProcedureWaypoint) currPoint.getPoint();
                if (!interceptWaypointTypes.contains(currProcWp.getType()))
                    continue;

                Coordinates intcCoords = null;
                ProcedureWaypoint newProcedureWaypoint = null;
                double declination = geoMag.getDeclination(currProcWp.getCoordinates().getLatitude(),
                        currProcWp.getCoordinates().getLongitude());

                switch (currProcWp.getType()) {
                    case DME_INTERCEPT:
                        intcCoords = ProcedureGeometry.calculateDmeIntercept(
                                prevPoint.getCoordinates(),
                                currPoint.getCoordinates(),
                                magneticToTrue(currProcWp.getHeadingCourseValue(), declination),
                                currProcWp.getDmeToIntercept());
                        break;
                    case INTERCEPT:
                    case VOR_RADIAL_INTERCEPT:
                        intcCoords = ProcedureGeometry.calculateVorIntercept(
                                prevPoint.getCoordinates(),
                                currPoint.getCoordinates(),
                                magneticToTrue(currProcWp.getHeadingCourseValue(), declination),
                                magneticToTrue(currProcWp.getRadialToIntercept(), declination));
                        break;
                    default:
                        break;
                }

                if (intcCoords != null)
                    newProcedureWaypoint = makeProcedureWaypointForInterception(currProcWp, intcCoords);

                if (intcCoords == null || newProcedureWaypoint == null)
                    wpToRemove.add(currPoint);
                else
                    depTempList.set(i, new Waypoint(newProcedureWaypoint));
            }

            depTempList.removeAll(wpToRemove);

            return depTempList;
        }

        private List<Waypoint> generateArriveWaypoints() {
            List<Waypoint> arrTempList = new ArrayList<>();
            List<Waypoint> wpToRemove = new ArrayList<>();

            if (toLndZone == null) {
                arrTempList.add(new Waypoint(to));
                return arrTempList;
            }

            if (starTransition != null) {
                arrTempList.addAll(
                        starTransition.getWaypointList()
                                .stream()
                                .filter(w -> procedureWaypointTypes.contains(w.getType()))
                                .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                .map(Waypoint::new)
                                .toList());
            }
            if (star != null) {
                arrTempList.addAll(
                        star.getWaypointList()
                                .stream()
                                .filter(w -> procedureWaypointTypes.contains(w.getType()))
                                .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                .map(Waypoint::new)
                                .toList());
            }
            if (starRnwTransition != null) {
                arrTempList.addAll(starRnwTransition.getWaypointList()
                        .stream()
                        .filter(w -> procedureWaypointTypes.contains(w.getType()))
                        .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                        .map(Waypoint::new)
                        .toList());
            }
            if (approachTransition != null) {
                arrTempList.addAll(approachTransition.getWaypointList()
                        .stream()
                        .filter(w -> procedureWaypointTypes.contains(w.getType()))
                        .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                        .map(Waypoint::new)
                        .toList());
            }
            if (approach != null) {
                arrTempList.addAll(approach.getWaypointList()
                        .stream()
                        .filter(w -> procedureWaypointTypes.contains(w.getType()))
                        .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                        .map(Waypoint::new)
                        .toList());
            }
            arrTempList.addAll(
                    getLandingZonePoints(toLndZone).stream()
                            .map(Waypoint::new)
                            .toList());

            removeDuplicates(arrTempList);

            for (int i = 1; i < arrTempList.size(); i++) {
                Waypoint prevPoint = arrTempList.get(i - 1);
                Waypoint currPoint = arrTempList.get(i);
                ProcedureWaypoint currProcWp;

                if (!procedureMapPointTypes.contains(currPoint.getPoint().getMapPointType()))
                    continue;
                currProcWp = (ProcedureWaypoint) currPoint.getPoint();
                if (!interceptWaypointTypes.contains(currProcWp.getType()))
                    continue;

                Coordinates intcCoords = null;
                ProcedureWaypoint newProcedureWaypoint = null;
                double declination = geoMag.getDeclination(currProcWp.getCoordinates().getLatitude(),
                        currProcWp.getCoordinates().getLongitude());

                switch (currProcWp.getType()) {
                    case DME_INTERCEPT:
                        intcCoords = ProcedureGeometry.calculateDmeIntercept(
                                prevPoint.getCoordinates(),
                                currPoint.getCoordinates(),
                                magneticToTrue(currProcWp.getHeadingCourseValue(), declination),
                                currProcWp.getDmeToIntercept());
                        break;
                    case INTERCEPT:
                    case VOR_RADIAL_INTERCEPT:
                        intcCoords = ProcedureGeometry.calculateVorIntercept(
                                prevPoint.getCoordinates(),
                                currPoint.getCoordinates(),
                                magneticToTrue(currProcWp.getHeadingCourseValue(), declination),
                                magneticToTrue(currProcWp.getRadialToIntercept(), declination));
                        break;
                    default:
                        break;
                }

                if (intcCoords != null)
                    newProcedureWaypoint = makeProcedureWaypointForInterception(currProcWp, intcCoords);

                if (intcCoords == null || newProcedureWaypoint == null)
                    wpToRemove.add(currPoint);
                else
                    arrTempList.set(i, new Waypoint(newProcedureWaypoint));
            }

            arrTempList.removeAll(wpToRemove);

            return arrTempList;
        }

        private void removeDuplicates(List<Waypoint> wplist) {
            List<Integer> indexesToDelete = new ArrayList<>();

            for (int i = 1; i < wplist.size(); i++) {
                MapPoint prevPoint = wplist.get(i - 1).getPoint();
                MapPoint currPoint = wplist.get(i).getPoint();

                if (currPoint.getId().equals(prevPoint.getId())
                        && currPoint.getCoordinates().equals(prevPoint.getCoordinates()))
                    indexesToDelete.add(i);
            }

            if (indexesToDelete.isEmpty())
                return;

            indexesToDelete.reversed().forEach(index -> wplist.remove(index.intValue()));
        }

        private double magneticToTrue(double magnetic, double variation) {
            return (magnetic + variation + 360) % 360;
        }

        private ProcedureWaypoint makeProcedureWaypointForInterception(ProcedureWaypoint currProcWp,
                Coordinates intcCoords) {
            return new ProcedureWaypoint(
                    currProcWp.getSequentialId(),
                    currProcWp.getName(),
                    Type.NORMAL,
                    intcCoords,
                    currProcWp.getSpeed(),
                    currProcWp.getAltitude(),
                    currProcWp.getAltitudeConsuetude(),
                    currProcWp.getAltitudeRestriction(),
                    currProcWp.getFlytype(),
                    currProcWp.getHeadingCourse(),
                    currProcWp.getHeadingCourseValue(),
                    currProcWp.getRadialToIntercept(),
                    currProcWp.getDmeToIntercept(),
                    currProcWp.getSpecialTurn(),
                    currProcWp.getHldRadOrInbd(),
                    currProcWp.getHldRadValue(),
                    currProcWp.getHldTurn(),
                    currProcWp.getHldTimeOrDist(),
                    currProcWp.getHldTdValue(),
                    currProcWp.getMapPointType());
        }

        public record RouteResult(
                List<Waypoint> departure,
                List<Waypoint> route,
                List<Waypoint> arrive) {
        }

        public class MissedPropertyException extends RuntimeException {

            public MissedPropertyException() {
                super();
            }

            public MissedPropertyException(String message) {
                super(message);
            }

        }

    }

    public static class FlightPlanUtils {

        private final static TSAGeoMag geoMag = new TSAGeoMag();

        private static void populateWaypoints(AirDataManager dataManager, List<Waypoint> wpList) {
            Waypoint firstPoint = wpList.get(0);

            firstPoint.setDistance(0d);
            firstPoint.setBearing(0);
            firstPoint.setMagneticDeclination(
                    (int) Math.round(geoMag.getDeclination(firstPoint.getCoordinates().getLatitude(),
                            firstPoint.getCoordinates().getLongitude())));

            for (int i = 1; i < wpList.size(); i++) {
                MapPoint startPoint = wpList.get(i - 1).getPoint();
                MapPoint endPoint = wpList.get((i)).getPoint();
                double distance = EarthMath.distVincentyNm(startPoint.getCoordinates(), endPoint.getCoordinates());
                double bearing = EarthMath.bearing(startPoint.getCoordinates(), endPoint.getCoordinates());
                double magneticDeclination = geoMag.getDeclination(
                        endPoint.getCoordinates().getLatitude(),
                        endPoint.getCoordinates().getLongitude());
                Optional<String> airwayResult = dataManager.getAirway(startPoint, endPoint);
                Waypoint currPoint = wpList.get(i);

                currPoint.setDistance(distance);
                currPoint.setBearing((int) Math.round(bearing));
                currPoint.setMagneticDeclination((int) Math.round(magneticDeclination));
                currPoint.setAirway(airwayResult.orElse(null));
            }
            setAltitudeConstraints(wpList);
        }

        private static void setAltitudeConstraints(List<Waypoint> wpList) {
            wpList.forEach(wp -> {
                if (!procedureMapPointTypes.contains(wp.getPoint().getMapPointType()))
                    return;
                ProcedureWaypoint pWp = (ProcedureWaypoint) wp.getPoint();
                wp.setAltitudeRestriction(pWp.getAltitude());
                wp.setRestrictionType(pWp.getAltitudeRestriction());
            });
        }

        public static void setCruiseProfile(Flightplan flightplan, AirDataManager dataManager, int cruiseSpeedTas,
                int cruiseAltitudeFt, int climbRatio, int descendRatio) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            Objects.requireNonNull(dataManager, "dataManager can't be null");

            flightplan.cruiseSpeedTas = cruiseSpeedTas;
            flightplan.cruiseAltitudeFt = cruiseAltitudeFt;
            flightplan.climbRatio = climbRatio;
            flightplan.descendRatio = descendRatio;

            List<Waypoint> waypointList;
            Waypoint currPoint;
            Waypoint prevPoint;
            double time_in_min;
            double currAltitude = (double) dataManager.getPort(flightplan.from).get().getElevation();

            waypointList = Stream.of(flightplan.departureList, flightplan.routeList, flightplan.arriveList)
                    .flatMap(List::stream).toList();
            if (climbRatio > 0) {
                // Climb
                for (int i = 0; i < waypointList.size(); i++) {
                    currPoint = waypointList.get(i);

                    // LandingZone
                    if (portOrLndzPointTypes.contains(currPoint.getPoint().getMapPointType()))
                        currPoint.setAltitude((int) Math.round(currAltitude));

                    // Climb and cruise
                    if (currAltitude < cruiseAltitudeFt) {
                        time_in_min = switch (currPoint.getPoint().getMapPointType()) {
                            case SID_RUNWAY_TRANSITION -> (currPoint.getDistance() / (cruiseSpeedTas * 0.45)) * 60;
                            case SID_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
                            case SID_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.60)) * 60;
                            default -> (currPoint.getDistance() / (cruiseSpeedTas * 0.75)) * 60;
                        };
                        currAltitude = currAltitude + climbRatio * time_in_min;
                        if (procedureMapPointTypes.contains(currPoint.getPoint().getMapPointType())) {
                            ProcedureWaypoint pWp = (ProcedureWaypoint) currPoint.getPoint();
                            int altitudeRestriction = pWp.getAltitude();

                            if ((double) altitudeRestriction > currAltitude)
                                currAltitude = (double) altitudeRestriction;
                        }
                        if (currAltitude >= cruiseAltitudeFt)
                            currAltitude = cruiseAltitudeFt;
                    }
                    currPoint.setAltitude((int) Math.round(currAltitude));
                }
            } else
                waypointList.forEach(point -> point.setAltitude(cruiseAltitudeFt));

            if (descendRatio > 0) {
                // Descend
                currAltitude = (double) dataManager.getPort(flightplan.to).get().getElevation();
                for (int i = waypointList.size() - 1; i >= 1; i--) {
                    currPoint = waypointList.get(i);

                    if (portOrLndzPointTypes.contains(currPoint.getPoint().getMapPointType())) {
                        currPoint.setAltitude((int) Math.round(currAltitude));
                        continue;
                    }

                    prevPoint = waypointList.get(i + 1);

                    time_in_min = switch (currPoint.getPoint().getMapPointType()) {
                        case STAR_TRANSITION_WAYPOINT -> (prevPoint.getDistance() / (cruiseSpeedTas *
                                0.75)) * 60;
                        case STAR_WAYPOINT -> (prevPoint.getDistance() / (cruiseSpeedTas * 0.65)) *
                                60;
                        case STAR_RUNWAY_TRANSITION -> (prevPoint.getDistance() / (cruiseSpeedTas *
                                0.60)) * 60;
                        case APPROACH_TRANSITION_WAYPOINT -> (prevPoint.getDistance() /
                                (cruiseSpeedTas * 0.55)) * 60;
                        case APPROACH_WAYPOINT -> (prevPoint.getDistance() / (cruiseSpeedTas * 0.55))
                                * 60;
                        default -> (prevPoint.getDistance() / (cruiseSpeedTas * 0.85)) * 60;
                    };
                    currAltitude = currAltitude + descendRatio * time_in_min;
                    if (procedureMapPointTypes.contains(currPoint.getPoint().getMapPointType())) {
                        ProcedureWaypoint pWp = (ProcedureWaypoint) currPoint.getPoint();
                        int altitudeRestriction = pWp.getAltitude();

                        if ((double) altitudeRestriction > currAltitude)
                            currAltitude = (double) altitudeRestriction;
                    }
                    if (currAltitude > cruiseAltitudeFt) {
                        currPoint.setAltitude((int) Math.round(currAltitude));
                        break;
                    }
                    currPoint.setAltitude((int) Math.round(currAltitude));
                }
            }
        }

        public static void replaceRoutePoints(Flightplan flightplan, AirDataManager dataManager,
                List<? extends MapPoint> routePoints) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            Objects.requireNonNull(dataManager, "dataManager can't be null");
            Objects.requireNonNull(routePoints, "routePoints can't be null");

            List<Waypoint> previousRoute = flightplan.routeList;
            boolean[] preserved = new boolean[previousRoute.size()];
            List<Waypoint> updatedRoute = new ArrayList<>(routePoints.size());

            for (MapPoint point : routePoints) {
                Objects.requireNonNull(point, "route point can't be null");
                if (point.getMapPointType() != MapPointType.CUSTOM_POINT
                        && point.getMapPointType() != MapPointType.FIX
                        && point.getMapPointType() != MapPointType.INTERSECTION
                        && point.getMapPointType() != MapPointType.NAV_AID) {
                    throw new IllegalArgumentException("route point type can't be edited");
                }
                Waypoint updatedWaypoint = new Waypoint(point);
                for (int i = 0; i < previousRoute.size(); i++) {
                    Waypoint previousWaypoint = previousRoute.get(i);
                    if (!preserved[i] && samePoint(previousWaypoint.getPoint(), point)) {
                        updatedWaypoint.setAltitude(previousWaypoint.getAltitude());
                        preserved[i] = true;
                        break;
                    }
                }
                updatedRoute.add(updatedWaypoint);
            }

            flightplan.routeList = updatedRoute;
            List<Waypoint> fullRoute = Stream.of(
                    flightplan.departureList,
                    flightplan.routeList,
                    flightplan.arriveList)
                    .flatMap(List::stream)
                    .toList();
            populateWaypoints(dataManager, fullRoute);

            if (flightplan.cruiseSpeedTas > 0 && flightplan.cruiseAltitudeFt > 0) {
                setCruiseProfile(flightplan, dataManager,
                        flightplan.cruiseSpeedTas,
                        flightplan.cruiseAltitudeFt,
                        flightplan.climbRatio,
                        flightplan.descendRatio);
            }
        }

        private static boolean samePoint(MapPoint first, MapPoint second) {
            if (!first.getId().equals(second.getId())
                    || first.getMapPointType() != second.getMapPointType()
                    || Math.abs(first.getCoordinates().getLatitude()
                            - second.getCoordinates().getLatitude()) > 1e-6
                    || Math.abs(first.getCoordinates().getLongitude()
                            - second.getCoordinates().getLongitude()) > 1e-6) {
                return false;
            }
            if (first instanceof NavAid firstNavAid && second instanceof NavAid secondNavAid)
                return firstNavAid.getNavAidType() == secondNavAid.getNavAidType();
            return true;
        }

        public static double getCruiseLength(Flightplan flightplan) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");
            return flightplan.routeList.stream()
                    .mapToDouble(waypoint -> Objects.requireNonNull(waypoint).getDistance())
                    .sum();
        }

        public static double getFlightTimeHours(Flightplan flightplan, int cruiseSpeedTas, int cruiseAltitudeFt,
                int climbRatioFpm, int descendRatioFpm) {
            Objects.requireNonNull(flightplan, "flightplan can't be null");

            if (cruiseSpeedTas <= 0)
                throw new IllegalArgumentException("cruiseSpeedTas must be positive");

            double totalDistanceNm;
            double climbTimeHours;
            double descendTimeHours;
            double climbSpeedTas;
            double descendSpeedTas;
            double climbDistanceNm;
            double descendDistanceNm;
            double remainingDistanceNm;
            double cruiseTimeHours;

            totalDistanceNm = getCruiseLength(flightplan);
            if (totalDistanceNm <= 0d || cruiseAltitudeFt <= 0) {
                return 0d;
            }

            climbTimeHours = climbRatioFpm > 0
                    ? cruiseAltitudeFt / (double) climbRatioFpm / 60d
                    : 0d;
            descendTimeHours = descendRatioFpm > 0
                    ? cruiseAltitudeFt / (double) descendRatioFpm / 60d
                    : 0d;
            climbSpeedTas = cruiseSpeedTas * 0.75;
            descendSpeedTas = cruiseSpeedTas * 0.85;
            climbDistanceNm = climbSpeedTas * climbTimeHours;
            descendDistanceNm = descendSpeedTas * descendTimeHours;
            remainingDistanceNm = totalDistanceNm - climbDistanceNm - descendDistanceNm;

            // Short-haul flight: does not reach cruising altitude; climb and descent phases
            // are scaled proportionally.
            if (remainingDistanceNm <= 0d) {
                double requiredDistanceNm;
                double scale;

                requiredDistanceNm = climbDistanceNm + descendDistanceNm;
                if (requiredDistanceNm <= 0d) {
                    return totalDistanceNm / cruiseSpeedTas;
                }
                scale = totalDistanceNm / requiredDistanceNm;

                return (climbTimeHours + descendTimeHours) * scale;
            }

            cruiseTimeHours = remainingDistanceNm / cruiseSpeedTas;

            return climbTimeHours + cruiseTimeHours + descendTimeHours;
        }

        public static FlightplanDTO toDTO(Flightplan flightplan, int cruiseSpeedTas, int cruiseAltitudeFt,
                int climbRatio, int descendRatio) throws ParserConfigurationException,
                TransformerException {
            Objects.requireNonNull(flightplan, "flightplan can't be null.");

            double length = getCruiseLength(flightplan);
            double estTime = cruiseSpeedTas <= 0 ? 0d
                    : getFlightTimeHours(flightplan, cruiseSpeedTas, cruiseAltitudeFt,
                            climbRatio, descendRatio);
            List<WaypointDTO> depWpList = flightplan.departureList
                    .stream()
                    .map(wp -> Objects.requireNonNull(wp, "departure waypoint can't be null").toDTO())
                    .toList();
            List<WaypointDTO> wpList = flightplan.routeList
                    .stream()
                    .map(waypoint -> Objects.requireNonNull(waypoint, "waypoint can't be null").toDTO())
                    .toList();
            List<WaypointDTO> arrWpList = flightplan.arriveList
                    .stream()
                    .map(wp -> Objects.requireNonNull(wp, "arrive waypoint can't be null").toDTO())
                    .toList();
            String base64Xml = Base64.getEncoder().encodeToString(getXml(flightplan).getBytes(StandardCharsets.UTF_8));

            return new FlightplanDTO(
                    flightplan.planId,
                    flightplan.from,
                    flightplan.to,
                    length == 0 ? null : length,
                    estTime == 0 ? null : estTime,
                    depWpList,
                    wpList,
                    arrWpList,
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
                    sid.setTextContent(
                            (flightplan.sid == null || flightplan.sid.isBlank()) ? "(none)" : flightplan.sid);
                    departure.appendChild(sid);

                    Element sidTransition = doc.createElement("transition");
                    sidTransition.setAttribute("type", "string");
                    sidTransition
                            .setTextContent(
                                    (flightplan.sidTransition == null || flightplan.sidTransition.isBlank()) ? "(none)"
                                            : flightplan.sidTransition);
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
                    star.setTextContent(
                            (flightplan.star == null || flightplan.star.isBlank()) ? "(none)" : flightplan.star);
                    destination.appendChild(star);

                    Element starTransition = doc.createElement("transition");
                    starTransition.setAttribute("type", "string");
                    starTransition
                            .setTextContent((flightplan.starTransition == null || flightplan.starTransition.isBlank())
                                    ? "(none)"
                                    : flightplan.starTransition);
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
                    List<MapPointType> typesToExclude = List.of(
                            MapPointType.LANDING_ZONE_START,
                            MapPointType.LANDING_ZONE_END,
                            MapPointType.LANDING_ZONE_HELIPAD);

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
                    Stream.of(flightplan.departureList, flightplan.routeList, flightplan.arriveList)
                            .flatMap(List::stream)
                            .filter(currWp -> !typesToExclude.contains(currWp.getPoint().getMapPointType()))
                            .forEach(fCurrWp -> {
                                fCurrWp.getWaypointAsXmlElement(doc).ifPresent(element -> {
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
