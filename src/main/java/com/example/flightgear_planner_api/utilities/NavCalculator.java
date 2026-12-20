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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Intersection;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

@Service
public class NavCalculator {

    private static final Logger log = LoggerFactory.getLogger(NavCalculator.class);

    private volatile boolean isInitialized = false;

    private static final double MIN_DISTANCE = 10d;
    private static final double MAX_DISTANCE = 30d;

    private AirDataManager dataManager;
    private Map<String, List<Node>> graphMap = new HashMap<>();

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
            List<? extends NavAid> navAidResult = dataManager.getNavAid(point.getValue_1(), point.getValue_2());
            List<? extends Fix> fixResult = dataManager.getFix(point.getValue_1(), point.getValue_2());
            List<? extends Intersection> interResult = dataManager.getIntersection(point.getValue_1(),
                    point.getValue_2());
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

    public synchronized List<MapPoint> generateRoute(MapPoint depPoint, MapPoint arrPoint, AirwaySegmentType airwayType,
            PathAlgorithm pathAlgorithm, List<MapPoint> reservedPoints) {
        log.info("Start of route calculation from {} to {}.", depPoint.getId(), arrPoint.getId());

        Objects.requireNonNull(depPoint, "depPoint can't be null");
        Objects.requireNonNull(arrPoint, "arrPoint can't be null");
        Objects.requireNonNull(airwayType, "airwayType can't be null");
        Objects.requireNonNull(pathAlgorithm, "pathAlgorithm can't be null");
        Objects.requireNonNull(reservedPoints, "reservedPoints can't be null");

        Node depNode;
        Node arrNode;

        List<MapPoint> resPoints;

        boolean routeFound;
        List<Node> routePath;
        List<MapPoint> route;

        /* Departure-Arrive section */

        depNode = findBestGraphNode(depPoint).orElse(new Node(depPoint, NodeType.TEMP));
        arrNode = findBestGraphNode(arrPoint).orElse(new Node(arrPoint, NodeType.TEMP));

        if (depNode.type.equals(NodeType.TEMP))
            connectNode(depNode);
        if (arrNode.type.equals(NodeType.TEMP))
            connectNode(arrNode);

        /* Set reserved points section */

        final Node dNode = depNode;
        final Node aNode = arrNode;

        resPoints = new ArrayList<>(reservedPoints);
        resPoints.removeIf(
                rPoint -> rPoint.getId().equals(dNode.id) && rPoint.getCoordinates().equals(dNode.coordinates));
        resPoints.removeIf(
                rPoint -> rPoint.getId().equals(aNode.id) && rPoint.getCoordinates().equals(aNode.coordinates));
        setReservedNodes(resPoints);

        /* Route calculation section */

        routeFound = switch (pathAlgorithm) {
            case A_STAR -> calculateByAStar(depNode, arrNode, airwayType);
            case DIJKSTRA -> calculateByDijkstra(depNode, arrNode, airwayType);
        };

        if (!routeFound) {
            disconnectNode(depNode);
            disconnectNode(arrNode);
            resetGraph();
            depNode = null;
            arrNode = null;
            log.info("End of route calculation from {} to {} with no route found.", depPoint.getId(), arrPoint.getId());
            return List.of();
        }

        routePath = getPath(arrNode);
        disconnectNode(depNode);
        disconnectNode(arrNode);
        resetGraph();
        depNode = null;
        arrNode = null;
        route = routePath.stream().map(node -> node.point).toList();

        log.info("End of route calculation from {} to {} with route found.", depPoint.getId(), arrPoint.getId());

        return route;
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

    private void setReservedNodes(List<MapPoint> reservedPoints) {
        reservedPoints.stream().forEach(rp -> {
            if (!graphMap.containsKey(rp.getId()))
                return;

            List<Node> nodeList = graphMap.get(rp.getId());
            nodeList.forEach(node -> {
                if (node.coordinates.equals(rp.getCoordinates()))
                    node.isReserved = true;
            });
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
            node.isReserved = false;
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

                if (leg.nextNode.isReserved)
                    return;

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

            if (currentNode.isReserved)
                continue;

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
        private boolean isReserved = false;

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
