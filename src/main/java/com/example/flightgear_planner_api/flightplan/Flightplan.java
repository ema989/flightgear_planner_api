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

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.entities.CustomMapPoint;
import com.example.flightgear_planner_api.air_data.entities.Helipad;
import com.example.flightgear_planner_api.air_data.entities.LandRunway;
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
import com.example.flightgear_planner_api.utilities.IntcCalculator;
import com.example.flightgear_planner_api.utilities.NavCalculator;
import com.example.flightgear_planner_api.utilities.NavCalculator.PathAlgorithm;
import com.example.flightgear_planner_api.utilities.TSAGeoMag;

public class Flightplan {

    private static final List<Type> procedureTypes = List.of(
            Type.NORMAL,
            Type.RUNWAY);
    private static final List<Type> interceptTypes = List.of(
            Type.INTERCEPT,
            Type.VOR_RADIAL_INTERCEPT,
            Type.DME_INTERCEPT);

    private String name;
    private String description;
    private String comments;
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
    private List<Waypoint> waypointList;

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
            List<Waypoint> waypointList) {
        this.from = from;
        this.fromLndZone = fromLndZone;
        this.to = to;
        this.toLndZone = toLndZone;
        this.sidTransitionRunway = sidRunwayTransition;
        this.sid = sid;
        this.starTransition = sidTransition;
        this.approachTransition = approachTransition;
        this.approach = approach;
        this.waypointList = waypointList;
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

    public List<Waypoint> getWaypointList() {
        return waypointList;
    }

    public static Builder builder(AirDataManager dataManager, NavCalculator navCalculator) {
        return new Builder(dataManager, navCalculator);
    }

    public static class Builder {

        // See interception section of departure and arrive waypoints.
        // private final static TSAGeoMag geoMag = new TSAGeoMag();

        private AirDataManager dataManager;
        private NavCalculator navCalculator;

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

        public Flightplan build() {
            MapPoint depPoint;
            MapPoint arrPoint;
            List<MapPoint> route;
            List<Waypoint> wpList;

            checkMinimumProperties();

            depPoint = getDepartureMapPoint();
            arrPoint = getArriveMapPoint();
            route = new ArrayList<>(navCalculator.generateRoute(depPoint, arrPoint, airwayType, pathAlgorithm));
            route.removeFirst();
            route.removeLast();
            wpList = createWaypointList(route);
            FlightPlanUtils.populateWaypoints(dataManager, wpList);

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
                    wpList);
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

        private List<Waypoint> createWaypointList(List<MapPoint> mapPointList) {
            List<Waypoint> wpList = new ArrayList<>();
            List<Waypoint> depWaypoints = generateDepartureWaypoints();
            List<Waypoint> arrWaypoints = generateArriveWaypoints();

            wpList.addAll(depWaypoints);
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
                wpList.add(new Waypoint(mapPointList.get(i)));
            }
            wpList.addAll(arrWaypoints);

            return wpList;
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
            List<ProcedureWaypoint> intcTempList;

            if (fromLndZone == null)
                depTempList.add(new Waypoint(from));
            else {
                intcTempList = new ArrayList<>();
                depTempList.addAll(
                        getLandingZonePoints(fromLndZone).stream()
                                .map(Waypoint::new)
                                .toList());
                if (sidRnwTransition != null) {
                    depTempList.addAll(sidRnwTransition.getWaypointList()
                            .stream()
                            .filter(w -> procedureTypes.contains(w.getType()))
                            // .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                            .map(Waypoint::new)
                            .toList());
                    intcTempList.addAll(
                            sidRnwTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (sid != null) {
                    depTempList.addAll(
                            sid.getWaypointList()
                                    .stream()
                                    .filter(w -> procedureTypes.contains(w.getType()))
                                    // .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                    .map(Waypoint::new)
                                    .toList());
                    intcTempList.addAll(
                            sid.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (sidTransition != null) {
                    depTempList.addAll(
                            sidTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> procedureTypes.contains(w.getType()))
                                    // .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                    .map(Waypoint::new)
                                    .toList());
                    intcTempList.addAll(
                            sidTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }

                removeDuplicates(depTempList);

                if (!depTempList.isEmpty() && !intcTempList.isEmpty()) {
                    int depIndex = 1;

                    for (ProcedureWaypoint intWp : intcTempList) {
                        for (int i = depIndex; i < depTempList.size(); i++) {
                            MapPoint currPoint = depTempList.get(i).getPoint();
                            MapPoint prevPoint = depTempList.get(i - 1).getPoint();
                            double declination = 0d;

                            // Evaluate to use for magnetic course: check if it works.
                            /*
                             * double declination = geoMag.getDeclination(
                             * currPoint.getCoordinates().getLatitude(),
                             * currPoint.getCoordinates().getLongitude());
                             */

                            if (currPoint.getCoordinates().equals(intWp.getCoordinates())) {
                                System.out.println("INTERCEPT " + currPoint.getId());
                                System.out.printf("%f %f %f %f %f %f", currPoint.getCoordinates().getLatitude(),
                                        currPoint.getCoordinates().getLongitude(),
                                        intWp.getRadialToIntercept() + declination,
                                        prevPoint.getCoordinates().getLatitude(),
                                        prevPoint.getCoordinates().getLongitude(),
                                        intWp.getHeadingCourseValue() + declination);

                                switch (intWp.getType()) {
                                    case DME_INTERCEPT:
                                        depTempList.set(i, new IntcWaypoint(currPoint, intWp.getDmeToIntercept(),
                                                IntcCalculator.radialForDmeIntercept(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue(),
                                                        intWp.getDmeToIntercept())));
                                        break;
                                    case INTERCEPT:
                                        depTempList.set(i, new IntcWaypoint(
                                                currPoint,
                                                intWp.getRadialToIntercept(),
                                                IntcCalculator.distanceNm(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        intWp.getRadialToIntercept() + declination,
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue() + declination)));
                                        break;
                                    case VOR_RADIAL_INTERCEPT:
                                        depTempList.set(i, new IntcWaypoint(
                                                currPoint,
                                                intWp.getRadialToIntercept(),
                                                IntcCalculator.distanceNm(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        intWp.getRadialToIntercept() + declination,
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue() + declination)));
                                        break;
                                    default:
                                        break;

                                }
                                depIndex = i;
                            }
                        }
                    }
                }
            }

            return depTempList;
        }

        private List<Waypoint> generateArriveWaypoints() {
            List<Waypoint> arrTempList = new ArrayList<>();
            List<ProcedureWaypoint> intcTempList;

            if (toLndZone == null)
                arrTempList.add(new Waypoint(to));
            else {
                intcTempList = new ArrayList<>();

                if (starTransition != null) {
                    arrTempList.addAll(
                            starTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> procedureTypes.contains(w.getType()))
                                    .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                    .map(Waypoint::new)
                                    .toList());
                    intcTempList.addAll(
                            starTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (star != null) {
                    arrTempList.addAll(
                            star.getWaypointList()
                                    .stream()
                                    .filter(w -> procedureTypes.contains(w.getType()))
                                    .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                                    .map(Waypoint::new)
                                    .toList());
                    intcTempList.addAll(
                            star.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (starRnwTransition != null) {
                    arrTempList.addAll(starRnwTransition.getWaypointList()
                            .stream()
                            .filter(w -> procedureTypes.contains(w.getType()))
                            .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                            .map(Waypoint::new)
                            .toList());
                    intcTempList.addAll(
                            starRnwTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (approachTransition != null) {
                    arrTempList.addAll(approachTransition.getWaypointList()
                            .stream()
                            .filter(w -> procedureTypes.contains(w.getType()))
                            .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                            .map(Waypoint::new)
                            .toList());
                    intcTempList.addAll(
                            approachTransition.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }
                if (approach != null) {
                    arrTempList.addAll(approach.getWaypointList()
                            .stream()
                            .filter(w -> procedureTypes.contains(w.getType()))
                            .takeWhile(w -> !w.getType().equals(Type.RUNWAY))
                            .map(Waypoint::new)
                            .toList());
                    intcTempList.addAll(
                            approach.getWaypointList()
                                    .stream()
                                    .filter(w -> interceptTypes.contains(w.getType()))
                                    .toList());
                }

                arrTempList.addAll(
                        getLandingZonePoints(toLndZone).stream()
                                .map(Waypoint::new)
                                .toList());

                removeDuplicates(arrTempList);

                if (!arrTempList.isEmpty() && !intcTempList.isEmpty()) {
                    int arrIndex = 1;

                    for (ProcedureWaypoint intWp : intcTempList) {
                        for (int i = arrIndex; i < arrTempList.size(); i++) {
                            MapPoint currPoint = arrTempList.get(i).getPoint();
                            MapPoint prevPoint = arrTempList.get(i - 1).getPoint();
                            double declination = 0d;

                            // Evaluate to use for magnetic course: check if it works.
                            /*
                             * declination = geoMag.getDeclination(
                             * currPoint.getCoordinates().getLatitude(),
                             * currPoint.getCoordinates().getLongitude());
                             */

                            if (currPoint.getCoordinates().equals(intWp.getCoordinates())) {
                                switch (intWp.getType()) {
                                    case DME_INTERCEPT:
                                        arrTempList.set(i, new IntcWaypoint(currPoint, intWp.getDmeToIntercept(),
                                                IntcCalculator.radialForDmeIntercept(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue(), intWp.getDmeToIntercept())));
                                        break;
                                    case INTERCEPT:
                                        arrTempList.set(i, new IntcWaypoint(
                                                currPoint,
                                                intWp.getRadialToIntercept(),
                                                IntcCalculator.distanceNm(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        intWp.getRadialToIntercept() + declination,
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue() + declination)));
                                        break;
                                    case VOR_RADIAL_INTERCEPT:
                                        arrTempList.set(i, new IntcWaypoint(
                                                currPoint,
                                                intWp.getRadialToIntercept(),
                                                IntcCalculator.distanceNm(
                                                        currPoint.getCoordinates().getLatitude(),
                                                        currPoint.getCoordinates().getLongitude(),
                                                        intWp.getRadialToIntercept() + declination,
                                                        prevPoint.getCoordinates().getLatitude(),
                                                        prevPoint.getCoordinates().getLongitude(),
                                                        intWp.getHeadingCourseValue() + declination)));
                                        break;
                                    default:
                                        break;

                                }
                                arrIndex = i;
                            }
                        }
                    }
                }
            }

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

        private static final List<MapPointType> procedureTypeCheckArray = Arrays.asList(
                MapPointType.SID_WAYPOINT,
                MapPointType.SID_TRANSITION_WAYPOINT,
                MapPointType.SID_RUNWAY_TRANSITION,
                MapPointType.STAR_WAYPOINT,
                MapPointType.STAR_TRANSITION_WAYPOINT,
                MapPointType.STAR_RUNWAY_TRANSITION,
                MapPointType.APPROACH_WAYPOINT,
                MapPointType.APPROACH_TRANSITION_WAYPOINT);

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
                if (!procedureTypeCheckArray.contains(wp.getPoint().getMapPointType()))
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
            return flightplan.waypointList.stream()
                    .mapToDouble(waypoint -> Objects.requireNonNull(waypoint).getDistance())
                    .sum();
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
            Objects.requireNonNull(flightplan, "flightplan can't be null.");

            double length = getCruiseLength(flightplan);
            double estTime = getCruiseTime(flightplan, cruiseSpeedTas, cruiseAltitudeFt,
                    climbRatio, descendRatio);
            List<WaypointDTO> wpList = flightplan.waypointList.stream()
                    .map(waypoint -> Objects.requireNonNull(waypoint, "waypoint can't be null").toDTO())
                    .toList();
            String base64Xml = Base64.getEncoder().encodeToString(getXml(flightplan).getBytes(StandardCharsets.UTF_8));

            return new FlightplanDTO(
                    flightplan.from,
                    flightplan.to,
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
                    flightplan.waypointList.stream()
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
