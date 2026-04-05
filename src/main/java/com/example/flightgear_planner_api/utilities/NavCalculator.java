package com.example.flightgear_planner_api.utilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Helipad;
import com.example.flightgear_planner_api.air_data.entities.Intersection;
import com.example.flightgear_planner_api.air_data.entities.LandRunway;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint.Type;
import com.example.flightgear_planner_api.air_data.entities.WaterRunway;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

@Service
public class NavCalculator {

    private static final Logger log = LoggerFactory.getLogger(NavCalculator.class);

    private volatile boolean isInitialized = false;

    private static final double MIN_DISTANCE = 10d;
    private static final double MAX_DISTANCE = 30d;

    private AirDataManager dataManager;
    private Map<String, List<Node>> graphMap = new HashMap<>();

    private static final List<Type> procedureTypes = List.of(
            Type.NORMAL,
            Type.RUNWAY);

    public boolean isInitialized() {
        return isInitialized;
    }

    /***************************
     * INITIALIZZATION SECTION *
     ***************************/

    public synchronized CompletableFuture<Void> initialize(AirDataManager dataManager) {
        Objects.requireNonNull(dataManager, "dataManager can't be null");

        if (isInitialized)
            return null;

        this.dataManager = dataManager;

        return CompletableFuture.runAsync(() -> {
            loadPointsToGraph();
            setLegsToGraph();

            isInitialized = true;
        });
    }

    private void loadPointsToGraph() {
        List<PairOfValues<String, Coordinates>> pointsToAdd = new ArrayList<>();
        List<PairOfValues<String, Coordinates>> distinctPoints;

        dataManager.getSegmentList().forEach(segment -> {
            pointsToAdd.add(new PairOfValues<>(segment.getStartId(), segment.getStartCoordinates()));
            pointsToAdd.add(new PairOfValues<>(segment.getEndId(), segment.getEndCoordinates()));
        });
        distinctPoints = pointsToAdd.parallelStream().distinct().toList();

        distinctPoints.parallelStream().forEach(point -> {
            List<NavAid> navAidResult = dataManager.getNavAid(point.getValue_1(), point.getValue_2());
            List<Fix> fixResult = dataManager.getFix(point.getValue_1(), point.getValue_2());
            List<Intersection> interResult = dataManager.getIntersection(point.getValue_1(), point.getValue_2());
            MapPoint choicedPoint;

            if (!navAidResult.isEmpty()) {
                choicedPoint = navAidResult.stream()
                        .max(Comparator.comparingInt(navAid -> navAid.getNavAidType().getPriority())).get();
                insertInGraph(choicedPoint.getId(), choicedPoint);
                return;
            }
            if (!fixResult.isEmpty()) {
                choicedPoint = fixResult.getFirst();
                insertInGraph(choicedPoint.getId(), choicedPoint);
                return;
            }
            if (!interResult.isEmpty()) {
                choicedPoint = interResult.getFirst();
                insertInGraph(choicedPoint.getId(), choicedPoint);
                return;
            }
            System.out.println(
                    "ERRORE -> Point not found -> " + point.getValue_1() + " " + point.getValue_2().toString());
        });
    }

    private synchronized void insertInGraph(String id, MapPoint point) {
        if (!graphMap.containsKey(id)) {
            graphMap.put(id, new ArrayList<>(Arrays.asList(new Node(point))));
            return;
        }
        graphMap.get(id).add(new Node(point));
    }

    @SuppressWarnings("CallToPrintStackTrace")
    private void setLegsToGraph() {
        dataManager.getSegmentList().parallelStream().forEach(segment -> {
            try {
                Optional<Node> startNode = graphMap.get(segment.getStartId()).stream()
                        .filter(node -> node.coordinates.equals(segment.getStartCoordinates())).findFirst();

                Optional<Node> endNode = graphMap.get(segment.getEndId()).stream()
                        .filter(node -> node.coordinates.equals(segment.getEndCoordinates())).findFirst();

                if (!startNode.isPresent())
                    throw new NodeNotFoundException(
                            "Start node " + segment.getStartId() + " of " + segment.getSegmentId()
                                    + " airway segment not found");
                if (!endNode.isPresent())
                    throw new NodeNotFoundException("End node " + segment.getEndId() + " of " + segment.getSegmentId()
                            + " airway segment not found");

                double distance = EarthMath.distVincentyNm(startNode.get().coordinates,
                        endNode.get().coordinates);

                Leg startLeg = new Leg(endNode.get(), distance, segment.getType());
                Leg endLeg = new Leg(startNode.get(), distance, segment.getType());

                synchronized (startNode.get()) {
                    startNode.get().legs.add(startLeg);
                }
                synchronized (endNode.get()) {
                    endNode.get().legs.add(endLeg);
                }
            } catch (NodeNotFoundException e) {
                e.printStackTrace();
            }
        });
    }

    /************************
     * SERACH TOUTE SECTION *
     ************************/

    public synchronized Optional<Route> generateRoute(String icaoDep, String depLnz, String sid, String sidTr,
            String icaoArr, String arrLnz, String star, String starTr, String approach, String approachTr,
            String airwayType, String pathAlgorithm) {
        log.info("Start of route calculation from {} to {}.", icaoDep, icaoArr);

        Node depNode;
        Node arrNode;

        List<MapPoint> departurePointList = new ArrayList<>();
        List<MapPoint> arrivePointList = new ArrayList<>();

        boolean routeFound = false;
        List<Node> path;
        Route route;

        if (icaoDep == null || icaoDep.isBlank() || !dataManager.checkIfIcaoExists(icaoDep))
            throw new IllegalArgumentException("Departure icao not exists");
        if (icaoArr == null || icaoArr.isBlank() ||!dataManager.checkIfIcaoExists(icaoArr))
            throw new IllegalArgumentException("Arrive icao not exists");

        depNode = new Node(dataManager.getPort(icaoDep).get(), NodeType.TEMP);
        arrNode = new Node(dataManager.getPort(icaoArr).get(), NodeType.TEMP);

        /* Departure section */

        departurePointList.addAll(getLandingZonePoints(icaoDep, depLnz));

        dataManager.getSid(icaoDep, sid).ifPresent(sidResult -> {
            sidResult.getRunwayTransitionList().stream().filter(rnwTr -> rnwTr.getRunway().equals(depLnz)).findFirst()
                    .ifPresent(rnwTr -> rnwTr.getWaypointList().stream()
                            .filter(wp -> procedureTypes.contains(wp.getType()))
                            .forEach(wp -> departurePointList.add(wp)));
            sidResult.getWaypointList().stream()
                    .filter(wp -> procedureTypes.contains(wp.getType()))
                    .forEach(wp -> departurePointList.add(wp));
            sidResult.getSidTransitionList().stream().filter(currSidTr -> currSidTr.getName().equals(sidTr)).findFirst()
                    .ifPresent(currSidTr -> currSidTr.getWaypointList().stream()
                            .filter(wp -> procedureTypes.contains(wp.getType()))
                            .forEach(wp -> departurePointList.add(wp)));
        });

        if (!departurePointList.isEmpty()) {
            Optional<Node> nodeResult = findBestGraphNode(departurePointList.getLast());
            if (nodeResult.isPresent())
                depNode = nodeResult.get();
            else {
                depNode = new Node(departurePointList.getLast(), NodeType.TEMP);
                connectNode(depNode);
            }
        } else
            connectNode(depNode);

        /* Arrive section */

        dataManager.getStar(icaoArr, star).ifPresent(starResult -> {
            starResult.getStarTransitionList().stream().filter(currStarTr -> currStarTr.getName().equals(starTr))
                    .findFirst()
                    .ifPresent(currStarTr -> currStarTr.getWaypointList().stream()
                            .filter(wp -> procedureTypes.contains(wp.getType()))
                            .forEach(wp -> arrivePointList.add(wp)));
            starResult.getWaypointList().stream()
                    .filter(wp -> procedureTypes.contains(wp.getType()))
                    .forEach(wp -> arrivePointList.add(wp));
            starResult.getRunwayTransitionList().stream()
                    .filter(currStarRnwTr -> currStarRnwTr.getRunway().equals(arrLnz)).findFirst()
                    .ifPresent(currStarRnwTr -> currStarRnwTr.getWaypointList().stream()
                            .filter(wp -> procedureTypes.contains(wp.getType()))
                            .forEach(wp -> arrivePointList.add(wp)));
        });

        dataManager.getApproach(icaoArr, approach).ifPresent(approachResult -> {
            approachResult.getApproachTransitionList().stream()
                    .filter(currAppTr -> currAppTr.getName().equals(approachTr)).findFirst()
                    .ifPresent(currAppTr -> currAppTr.getWaypointList().stream()
                            .filter(wp -> procedureTypes.contains(wp.getType()))
                            .forEach(wp -> arrivePointList.add(wp)));
            approachResult.getWaypointList().stream()
                    .filter(wp -> procedureTypes.contains(wp.getType()))
                    .takeWhile(getApproachPredicate()).forEach(wp -> arrivePointList.add(wp));
        });

        arrivePointList.addAll(getLandingZonePoints(icaoArr, arrLnz));

        if (!arrivePointList.isEmpty()) {
            Optional<Node> nodeResult = findBestGraphNode(arrivePointList.getFirst());
            if (nodeResult.isPresent())
                arrNode = nodeResult.get();
            else {
                arrNode = new Node(arrivePointList.getFirst(), NodeType.TEMP);
                connectNode(arrNode);
            }
        } else
            connectNode(arrNode);

        // Route calculation

        switch (pathAlgorithm) {
            case "A_STAR" -> routeFound = calculateByAStar(depNode, arrNode, AirwaySegmentType.valueOf(airwayType));
            case "DIJKSTRA" ->
                routeFound = calculateByDijkstra(depNode, arrNode, AirwaySegmentType.valueOf(airwayType));
        }

        // No route return

        if (!routeFound) {
            disconnectNode(depNode);
            disconnectNode(arrNode);
            resetGraph();
            log.info("End of route calculation from {} to {} with no route found.", icaoDep, icaoArr);
            return Optional.empty();
        }

        // Last operations before route return

        path = getPath(arrNode);

        disconnectNode(depNode);
        disconnectNode(arrNode);

        resetGraph();

        // Fix list

        smoothRoute(departurePointList);
        smoothRoute(arrivePointList);

        // Remove duplicates

        if (!departurePointList.isEmpty()) {
            String lastIdFromDeparture = departurePointList.getLast().getId();
            Coordinates lastCoordinatesFromDeparture = departurePointList.getLast().getCoordinates();
            String firstIdFromPath = path.getFirst().id;
            Coordinates firstCoordinatesFromPath = path.getFirst().coordinates;
            List<MapPoint> departureCleanedList = new ArrayList<>();

            if (lastIdFromDeparture.equals(firstIdFromPath)
                    && lastCoordinatesFromDeparture.equals(firstCoordinatesFromPath))
                path.removeFirst();
            departurePointList.forEach(p -> {
                if (departureCleanedList.isEmpty()
                        || !departureCleanedList.get(departureCleanedList.size() - 1).equals(p))
                    departureCleanedList.add(p);
            });
            departurePointList.clear();
            departurePointList.addAll(departureCleanedList);
        }

        if (!arrivePointList.isEmpty()) {
            String firstIdFromArrive = arrivePointList.getFirst().getId();
            Coordinates firstCoordinatesFromArrive = arrivePointList.getFirst().getCoordinates();
            String lastIdFromPath = path.getLast().id;
            Coordinates lastCoordinatesFromPath = path.getLast().coordinates;
            List<MapPoint> arriveCleanedList = new ArrayList<>();

            if (firstIdFromArrive.equals(lastIdFromPath) && firstCoordinatesFromArrive.equals(lastCoordinatesFromPath))
                path.removeLast();
            arrivePointList.forEach(p -> {
                if (arriveCleanedList.isEmpty() || !arriveCleanedList.get(arriveCleanedList.size() - 1).equals(p))
                    arriveCleanedList.add(p);
            });
            arrivePointList.clear();
            arrivePointList.addAll(arriveCleanedList);
        }

        // Route data object creation

        route = new Route();
        route.from = icaoDep;
        route.to = icaoArr;
        route.fromLdgZone = depLnz;
        route.toLdgZone = arrLnz;
        route.sid = sid;
        route.sidTransition = sidTr;
        route.star = star;
        route.starTransition = starTr;
        route.approach = approach;
        route.approachTransition = approachTr;
        route.route = new ArrayList<>();
        if (!departurePointList.isEmpty())
            departurePointList.forEach(point -> route.route.add(point));
        path.forEach(node -> route.route.add(node.point));
        if (!arrivePointList.isEmpty())
            arrivePointList.forEach(point -> route.route.add(point));

        log.info("End of route calculation from {} to {} with route found.", icaoDep, icaoArr);
        return Optional.of(route);
    }

    @SuppressWarnings("null")
    private void smoothRoute(List<MapPoint> pointList) {
        if (pointList.size() < 3)
            return;

        List<MapPoint> fixedList = new ArrayList<>();
        MapPoint prevPoint;
        MapPoint currPoint;
        MapPoint nextPoint;
        double distancePrevCurr;
        double distanceCurrNext;
        List<List<Coordinates>> newCoors;

        for (int i = 1; i < pointList.size(); i++) {
            prevPoint = pointList.get(i - 1);
            currPoint = pointList.get(i);
            nextPoint = i == (pointList.size() - 1) ? null : pointList.get(i + 1);

            if (i == pointList.size() - 1) {
                fixedList.add(pointList.getLast());
                break;
            }
            distancePrevCurr = EarthMath.distVincentyNm(prevPoint.getCoordinates(), currPoint.getCoordinates());
            distanceCurrNext = EarthMath.distVincentyNm(currPoint.getCoordinates(), nextPoint.getCoordinates());
            if (EarthMath.calculateTurnAngle(prevPoint.getCoordinates(), currPoint.getCoordinates(),
                    nextPoint.getCoordinates()) > 110d || distancePrevCurr < 1d || distanceCurrNext < 1d) {
                fixedList.add(prevPoint);
                continue;
            }
            newCoors = EarthMath.getSmoothPath(prevPoint.getCoordinates(), currPoint.getCoordinates(),
                    nextPoint.getCoordinates(),
                    3);
            fixedList.add(prevPoint);
            newCoors.getFirst().forEach(coords -> fixedList.add(new MapPoint() {

                @Override
                public String getId() {
                    return "(SMOOTH)";
                }

                @Override
                public Coordinates getCoordinates() {
                    return coords;
                }

                @Override
                public MapPointType getMapPointType() {
                    return MapPointType.CUSTOM_POINT;
                }

            }));
            fixedList.add(currPoint);
            newCoors.getLast().forEach(coords -> fixedList.add(new MapPoint() {

                @Override
                public String getId() {
                    return "(SMOOTH)";
                }

                @Override
                public Coordinates getCoordinates() {
                    return coords;
                }

                @Override
                public MapPointType getMapPointType() {
                    return MapPointType.CUSTOM_POINT;
                }

            }));
        }
        pointList.clear();
        pointList.addAll(fixedList.stream().distinct().toList());
    }

    private Predicate<ProcedureWaypoint> getApproachPredicate() {
        return new Predicate<ProcedureWaypoint>() {
            private boolean foundRunway = false;

            @Override
            public boolean test(ProcedureWaypoint wp) {
                if (foundRunway) {
                    return false;
                }
                if (wp.getType() == Type.RUNWAY) {
                    foundRunway = true;
                }
                return true;
            }
        };
    }

    private List<MapPoint> getLandingZonePoints(String icao, String designation) {
        Optional<LandingZone> lnzResult = dataManager.getLandingZone(icao, designation);
        LandingZone lnz;
        List<MapPoint> lnzPoints;

        if (lnzResult.isEmpty())
            return List.of();
        lnz = lnzResult.get();
        switch (lnz.getLandingPointType()) {
            case HELIPAD -> {
                Helipad helipad = (Helipad) lnz;
                lnzPoints = new ArrayList<>(1);
                lnzPoints.add(new MapPoint() {
                    @Override
                    public String getId() {
                        return designation;
                    }

                    @Override
                    public Coordinates getCoordinates() {
                        return helipad.getCoordinates();
                    }

                    @Override
                    public MapPointType getMapPointType() {
                        return MapPointType.LANDING_ZONE_HELIPAD;
                    }
                });
            }
            case LAND_RUNWAY -> {
                LandRunway lndRunway = (LandRunway) lnz;
                lnzPoints = new ArrayList<>(2);
                lnzPoints.add(new MapPoint() {

                    @Override
                    public String getId() {
                        return designation + "-1";
                    }

                    @Override
                    public Coordinates getCoordinates() {
                        return lndRunway.getStartCoordinates();
                    }

                    @Override
                    public MapPointType getMapPointType() {
                        return MapPointType.LANDING_ZONE_START;
                    }

                });
                lnzPoints.add(new MapPoint() {

                    @Override
                    public String getId() {
                        return designation + "-2";
                    }

                    @Override
                    public Coordinates getCoordinates() {
                        return lndRunway.getEndCoordinates();
                    }

                    @Override
                    public MapPointType getMapPointType() {
                        return MapPointType.LANDING_ZONE_END;
                    }

                });
            }
            case WATER_RUNWAY ->

            {
                WaterRunway wtrRunway = (WaterRunway) lnz;
                lnzPoints = new ArrayList<>(2);
                lnzPoints.add(new MapPoint() {

                    @Override
                    public String getId() {
                        return designation + "-1";
                    }

                    @Override
                    public Coordinates getCoordinates() {
                        return wtrRunway.getStartCoordinates();
                    }

                    @Override
                    public MapPointType getMapPointType() {
                        return MapPointType.LANDING_ZONE_START;
                    }

                });
                lnzPoints.add(new MapPoint() {

                    @Override
                    public String getId() {
                        return designation + "-2";
                    }

                    @Override
                    public Coordinates getCoordinates() {
                        return wtrRunway.getEndCoordinates();
                    }

                    @Override
                    public MapPointType getMapPointType() {
                        return MapPointType.LANDING_ZONE_END;
                    }

                });
            }
            default -> {
                return null;
            }
        }

        return lnzPoints;
    }

    private Optional<Node> findBestGraphNode(MapPoint referencePoint) {
        return !graphMap.containsKey(referencePoint.getId()) ? Optional.empty()
                : graphMap.get(referencePoint.getId()).stream()
                        .filter(node -> node.id.equals(referencePoint.getId())
                                && node.coordinates.equals(referencePoint.getCoordinates()))
                        .findFirst();
    }

    private void connectNode(Node nodeToConnect) {
        double[] currMinDistance = new double[1];
        double[] currMaxDistance = new double[1];
        List<Node> otherNodes = Collections.synchronizedList(new ArrayList<>());

        currMinDistance[0] = MIN_DISTANCE;
        currMaxDistance[0] = MAX_DISTANCE;
        while (otherNodes.isEmpty()) {
            graphMap.values().parallelStream().forEach(list -> {
                list.stream()
                        .filter(node -> {
                            double distance = EarthMath.distVincentyNm(node.coordinates, nodeToConnect.coordinates);
                            return distance >= currMinDistance[0] && distance <= currMaxDistance[0];
                        })
                        .forEach(node -> otherNodes.add(node));
            });
            currMinDistance[0] = currMaxDistance[0];
            currMaxDistance[0] += 5d;
        }
        otherNodes.forEach(otherNode -> {
            double distance = EarthMath.distVincentyNm(nodeToConnect.coordinates, otherNode.coordinates);
            nodeToConnect.legs.add(new Leg(otherNode, distance, null));
            otherNode.legs.add(new Leg(nodeToConnect, distance, null));
        });
    }

    private void disconnectNode(Node nodeToDisconnect) {
        if (nodeToDisconnect == null || nodeToDisconnect.type.equals(NodeType.STATIC))
            return;

        nodeToDisconnect.legs.forEach(leg -> {
            Node nextNode = leg.nextNode;
            nextNode.legs.removeIf(nextLeg -> nextLeg.nextNode.equals(nodeToDisconnect));
        });
        nodeToDisconnect.legs.clear();
    }

    private void resetGraph() {
        graphMap.values().parallelStream().forEach(list -> list.forEach(node -> {
            node.distance = Double.MAX_VALUE;
            node.previousNode = null;
        }));
    }

    private boolean calculateByDijkstra(Node departureNode, Node arriveNode, AirwaySegmentType segmentType) {
        PriorityQueue<Node> queue = new PriorityQueue<>();

        departureNode.distance = 0d;
        queue.add(departureNode);
        while (!queue.isEmpty()) {
            Node currentNode = queue.poll();

            if (currentNode.equals(arriveNode))
                return true;

            currentNode.legs.forEach(leg -> {
                double penalty = 0d;
                double newDistance;

                if (segmentType == AirwaySegmentType.HIGH && leg.type == AirwaySegmentType.LOW)
                    penalty = 50d;
                if (segmentType == AirwaySegmentType.LOW && leg.type == AirwaySegmentType.HIGH)
                    penalty = 50d;
                newDistance = currentNode.distance + leg.length + penalty;
                if (newDistance < leg.nextNode.distance) {
                    leg.nextNode.distance = newDistance;
                    leg.nextNode.previousNode = currentNode;
                    queue.add(leg.nextNode);
                }
            });
        }

        return false;
    }

    private boolean calculateByAStar(Node departureNode, Node arriveNode, AirwaySegmentType segmentType) {
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(
                n -> n.distance + EarthMath.distVincentyNm(n.coordinates, arriveNode.coordinates)));

        // Set of "closed" nodes (already visited with the minimum cost)
        Set<Node> closed = new HashSet<>();

        departureNode.distance = 0d;
        open.add(departureNode);

        while (!open.isEmpty()) {
            Node currentNode = open.poll();

            if (closed.contains(currentNode))
                continue;
            if (currentNode.equals(arriveNode))
                return true;

            closed.add(currentNode);
            for (Leg leg : currentNode.legs) {
                Node neighbor = leg.nextNode;

                if (closed.contains(neighbor))
                    continue;

                double penalty = (segmentType != leg.type) ? 50d : 0d;
                double tentativeG = currentNode.distance + leg.length + penalty;

                if (tentativeG < neighbor.distance) {
                    neighbor.distance = tentativeG;
                    neighbor.previousNode = currentNode;
                    open.add(neighbor);
                }
            }
        }

        return false;
    }

    private List<Node> getPath(Node arriveNode) {
        List<Node> path = new ArrayList<>();
        Node currNode = arriveNode;

        while (currNode != null) {
            path.add(currNode);
            currNode = currNode.previousNode;
        }
        Collections.reverse(path);

        return path;
    }

    /*******************************
     * GRAPH INNER CLASSES SECTION *
     *******************************/

    private static class Node implements Comparable<Node> {

        private String id;
        private Coordinates coordinates;
        private MapPoint point;
        private List<Leg> legs = new ArrayList<>(5);
        private Node previousNode;
        private double distance = Double.MAX_VALUE;
        private NodeType type = NodeType.STATIC;

        public Node(MapPoint point) {
            Objects.requireNonNull(point, "point can't be null");
            this.id = point.getId();
            this.coordinates = point.getCoordinates();
            this.point = point;
        }

        public Node(MapPoint point, NodeType type) {
            this(point);
            this.type = type;
        }

        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder();

            builder.append(point.getId()).append("\n");
            legs.forEach(leg -> builder.append("\t").append(leg.nextNode.id).append("\n"));

            return builder.toString();
        }

        @Override
        public int compareTo(Node arg0) {
            return Double.compare(distance, arg0.distance);
        }

    }

    private enum NodeType {
        STATIC,
        TEMP
    }

    private static class Leg {

        private Node nextNode;
        private double length;
        private AirwaySegmentType type;

        public Leg(Node nextNode, double length, AirwaySegmentType type) {
            Objects.requireNonNull(nextNode, "node can't be null");

            if (length < 0)
                throw new IllegalArgumentException("length can't be negative");

            this.nextNode = nextNode;
            this.length = length;
            this.type = type;
        }

    }

    /************************
     * PUBLIC ENUMS SECTION *
     ************************/

    public enum PathAlgorithm {
        A_STAR,
        DIJKSTRA
    }

    /************************
     * EXCHANGE DATA OBJECT *
     ************************/

    public class Route {

        private String from;
        private String to;
        private String fromLdgZone;
        private String toLdgZone;
        private String sid;
        private String sidTransition;
        private String star;
        private String starTransition;
        private String approach;
        private String approachTransition;
        private List<MapPoint> route;

        private Route() {
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public String getFromLdgZone() {
            return fromLdgZone;
        }

        public String getToLdgZone() {
            return toLdgZone;
        }

        public String getSid() {
            return sid;
        }

        public String getSidTransition() {
            return sidTransition;
        }

        public String getStar() {
            return star;
        }

        public String getStarTransition() {
            return starTransition;
        }

        public String getApproach() {
            return approach;
        }

        public String getApproachTransition() {
            return approachTransition;
        }

        public List<MapPoint> getRoute() {
            return route;
        }

    }

    /**********************
     * EXCEPTIONS SECTION *
     **********************/

    public class NodeNotFoundException extends Exception {

        public NodeNotFoundException() {
            super();
        }

        public NodeNotFoundException(String message) {
            super(message);
        }

    }

}
