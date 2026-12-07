package com.example.flightgear_planner_api.utilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Dme;
import com.example.flightgear_planner_api.air_data.entities.Dme.DmeType;
import com.example.flightgear_planner_api.air_data.entities.DmeIls;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Glideslope;
import com.example.flightgear_planner_api.air_data.entities.Helipad;
import com.example.flightgear_planner_api.air_data.entities.Intersection;
import com.example.flightgear_planner_api.air_data.entities.LandRunway;
import com.example.flightgear_planner_api.air_data.entities.Localizer;
import com.example.flightgear_planner_api.air_data.entities.MarkerBeacon;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Ndb;
import com.example.flightgear_planner_api.air_data.entities.NdbDme;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach.ApproachTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid.SidTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star.StarTransition;
import com.example.flightgear_planner_api.air_data.entities.Vor;
import com.example.flightgear_planner_api.air_data.entities.VorDme;
import com.example.flightgear_planner_api.air_data.entities.VorTac;
import com.example.flightgear_planner_api.air_data.entities.WaterRunway;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.airplane_data.entities.Plane;

@Service
public final class AirDataManager {

    private Map<String, Port> portMap;
    private Map<String, List<NavAid>> navAidMap; // Contains only navaids to navigate.
    private Map<String, List<Fix>> fixMap;
    private Map<String, List<Intersection>> intersectionMap;
    private List<AirwaySegment> segmentList;
    private Map<String, Procedure> procedureMap;
    private Map<String, String> icaoMacroAreasMap;
    private Map<String, String> icaoCountryPrefixesMap;
    private List<Plane> planeList;

    /***************************
     * INITIALIZZATION SECTION *
     ***************************/

    public CompletableFuture<Void> initialize(Map<String, Port> portMap, List<NavAid> navAidList,
            List<Fix> fixList, List<AirwaySegment> segmentList, Map<String, Procedure> procedureMap,
            Map<String, String> icaoMacroAreasMap, Map<String, String> icaoCountryPrefixesMap, List<Plane> planeList) {
        return CompletableFuture.runAsync(() -> {
            Objects.requireNonNull(portMap, "portMap can't be null");
            Objects.requireNonNull(navAidList, "navAidList can't be null");
            Objects.requireNonNull(fixList, "fixMap can't be null");
            Objects.requireNonNull(segmentList, "segmentList can't be null");
            Objects.requireNonNull(procedureMap, "procedureMap can't be null");
            Objects.requireNonNull(icaoMacroAreasMap, "icaoMacroAreasMap can't be null");
            Objects.requireNonNull(icaoCountryPrefixesMap, "icaoCountryPrefixesMap can't be null");
            Objects.requireNonNull(planeList, "planeList can't be null");

            if (portMap.isEmpty())
                throw new IllegalArgumentException("portMap can't be empty");
            if (navAidList.isEmpty())
                throw new IllegalArgumentException("navAidMap can't be empty");
            if (fixList.isEmpty())
                throw new IllegalArgumentException("fixMap can't be empty");
            if (segmentList.isEmpty())
                throw new IllegalArgumentException("segmentMap can't be empty");
            if (procedureMap.isEmpty())
                throw new IllegalArgumentException("procedureMap can't be empty");
            if (planeList.isEmpty())
                throw new IllegalArgumentException("planeList can't be empty");

            this.portMap = portMap;
            this.navAidMap = new HashMap<>();
            this.fixMap = new HashMap<>();
            this.intersectionMap = new HashMap<>();
            this.segmentList = segmentList;
            this.procedureMap = procedureMap;
            this.icaoMacroAreasMap = icaoMacroAreasMap;
            this.icaoCountryPrefixesMap = icaoCountryPrefixesMap;
            this.planeList = planeList;

            CompletableFuture<Void> normalizeFuture = normalizeData(navAidList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture<Void> fixFuture = addFixsToMap(fixList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture.allOf(normalizeFuture, fixFuture).join();

            findIntersections(segmentList);
        });
    }

    private CompletableFuture<Void> normalizeData(List<NavAid> navAidList) {
        return CompletableFuture.runAsync(() -> {
            List<Dme> dmeList = Collections.synchronizedList(new ArrayList<>());
            List<DmeIls> dmeIlsList = Collections.synchronizedList(new ArrayList<>());
            List<Glideslope> glideslopeList = Collections.synchronizedList(new ArrayList<>());
            List<Localizer> localizerList = Collections.synchronizedList(new ArrayList<>());
            List<MarkerBeacon> markerBeaconList = Collections.synchronizedList(new ArrayList<>());
            List<Ndb> ndbList = Collections.synchronizedList(new ArrayList<>());
            List<NdbDme> ndbDmeList = Collections.synchronizedList(new ArrayList<>());
            List<Vor> vorList = Collections.synchronizedList(new ArrayList<>());
            List<VorDme> vorDmeList = Collections.synchronizedList(new ArrayList<>());
            List<VorTac> vorTacList = Collections.synchronizedList(new ArrayList<>());

            navAidList.parallelStream().forEach(navAid -> {
                switch (navAid.getNavAidType()) {
                    case DME -> {
                        Dme dme = (Dme) navAid;
                        if (dme.getType().equals(DmeType.ILS_DME))
                            dmeIlsList.add((DmeIls) dme);
                        else
                            dmeList.add(dme);
                    }
                    case GLIDESLOPE -> glideslopeList.add((Glideslope) navAid);
                    case ILS_CAT_I -> localizerList.add((Localizer) navAid);
                    case ILS_CAT_II -> localizerList.add((Localizer) navAid);
                    case ILS_CAT_III -> localizerList.add((Localizer) navAid);
                    case LDA -> localizerList.add((Localizer) navAid);
                    case LOC -> localizerList.add((Localizer) navAid);
                    case MARKER_BEACON_IM -> markerBeaconList.add((MarkerBeacon) navAid);
                    case MARKER_BEACON_MM -> markerBeaconList.add((MarkerBeacon) navAid);
                    case MARKER_BEACON_OM -> markerBeaconList.add((MarkerBeacon) navAid);
                    case NDB -> ndbList.add((Ndb) navAid);
                    case NDB_DME -> ndbDmeList.add((NdbDme) navAid);
                    case SDF -> localizerList.add((Localizer) navAid);
                    case VOR -> vorList.add((Vor) navAid);
                    case VORTAC -> vorTacList.add((VorTac) navAid);
                    case VOR_DME -> vorDmeList.add((VorDme) navAid);
                    default -> System.out.println(navAid.getId() + " non è stato inserito in lista");
                }
            });

            CompletableFuture<Void> dmeFuture = associateDme(dmeList, ndbDmeList, vorDmeList, vorTacList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture<Void> glideslopeFuture = associateGlideSlope(glideslopeList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture<Void> localizerFuture = associateLocalizer(localizerList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture<Void> markerBeaconFuture = associateMarkerBeacon(markerBeaconList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture<Void> navAidListsFuture = addListsToNavAidMap(ndbList, ndbDmeList, vorList, vorDmeList,
                    vorTacList)
                    .handle((res, ex) -> {
                        if (ex != null)
                            ex.printStackTrace();
                        return null;
                    });
            CompletableFuture.allOf(dmeFuture, glideslopeFuture, localizerFuture, markerBeaconFuture, navAidListsFuture)
                    .join();
        });
    }

    private CompletableFuture<Void> associateDme(List<Dme> dmeList, List<NdbDme> ndbDmeList, List<VorDme> vorDmeList,
            List<VorTac> vorTacList) {
        return CompletableFuture.runAsync(() -> {
            dmeList.parallelStream().forEach(dme -> {
                if (dme.getAssociatedWith() != null) {
                    switch (dme.getAssociatedWith()) {
                        case NDB_DME -> {
                            for (NdbDme ndbDme : ndbDmeList) {
                                if (ndbDme.getId().equals(dme.getId())
                                        && ndbDme.getCoordinates().equals(dme.getCoordinates())) {
                                    ndbDme.setDme(dme);
                                    break;
                                }
                            }
                        }
                        case VORTAC -> {
                            for (VorTac vorTac : vorTacList) {
                                if (vorTac.getId().equals(dme.getId())
                                        && vorTac.getCoordinates().equals(dme.getCoordinates())) {
                                    vorTac.setDme(dme);
                                    break;
                                }
                            }
                        }
                        case VOR_DME -> {
                            for (VorDme vorDme : vorDmeList) {
                                if (vorDme.getId().equals(dme.getId())
                                        && vorDme.getCoordinates().equals(dme.getCoordinates())) {
                                    vorDme.setDme(dme);
                                    break;
                                }
                            }
                        }
                        default -> {
                        }
                    }
                } else {
                    boolean found = false;

                    for (NdbDme ndbDme : ndbDmeList) {
                        if (dme.getId().equals(ndbDme.getId())
                                && dme.getCoordinates().equals(ndbDme.getCoordinates())) {
                            found = true;
                            ndbDme.setDme(dme);
                        }
                    }
                    if (!found) {
                        for (VorTac vorTac : vorTacList) {
                            if (dme.getId().equals(vorTac.getId())
                                    && dme.getCoordinates().equals(vorTac.getCoordinates())) {
                                found = true;
                                vorTac.setDme(dme);
                            }
                        }
                    }
                    if (!found) {
                        for (VorDme vorDme : vorDmeList) {
                            if (dme.getId().equals(vorDme.getId())
                                    && dme.getCoordinates().equals(vorDme.getCoordinates())) {
                                found = true;
                                vorDme.setDme(dme);
                            }
                        }
                    }

                    if (!found)
                        addNavAidToMap(dme);
                }
            });
        });
    }

    private CompletableFuture<Void> associateGlideSlope(List<Glideslope> glideslopeList) {
        return CompletableFuture.runAsync(() -> {
            glideslopeList.parallelStream().forEach(glideslope -> {
                Port port = portMap.get(glideslope.getIcao());
                for (LandRunway rnw : port.getLandRnwList()) {
                    if (rnw.getDesignation().equals(glideslope.getRunway())) {
                        rnw.addNavAid(glideslope);
                        break;
                    }
                }
            });
        });
    }

    private CompletableFuture<Void> associateLocalizer(List<Localizer> localizerList) {
        return CompletableFuture.runAsync(() -> {
            localizerList.parallelStream().forEach(localizer -> {
                Port port = portMap.get(localizer.getIcao());
                for (LandRunway rnw : port.getLandRnwList()) {
                    if (rnw.getDesignation().equals(localizer.getRunway())) {
                        rnw.addNavAid(localizer);
                        break;
                    }
                }
            });
        });
    }

    private CompletableFuture<Void> associateMarkerBeacon(List<MarkerBeacon> markerBeaconList) {
        return CompletableFuture.runAsync(() -> {
            markerBeaconList.parallelStream().forEach(marker -> {
                Port port = portMap.get(marker.getIcao());
                for (LandRunway rnw : port.getLandRnwList()) {
                    if (rnw.getDesignation().equals(marker.getRunway())) {
                        rnw.addNavAid(marker);
                        break;
                    }
                }
            });
        });
    }

    private CompletableFuture<Void> addListsToNavAidMap(List<Ndb> ndbList, List<NdbDme> ndbDmeList, List<Vor> vorList,
            List<VorDme> vorDmeList, List<VorTac> vorTacList) {
        return CompletableFuture.runAsync(() -> {
            CompletableFuture<Void> ndbFuture = CompletableFuture
                    .runAsync(() -> ndbList.forEach(ndb -> addNavAidToMap(ndb)));
            CompletableFuture<Void> ndbDmeFuture = CompletableFuture
                    .runAsync(() -> ndbDmeList.forEach(ndbDme -> addNavAidToMap(ndbDme)));
            CompletableFuture<Void> vorFuture = CompletableFuture
                    .runAsync(() -> vorList.forEach(vor -> addNavAidToMap(vor)));
            CompletableFuture<Void> vorDmeFuture = CompletableFuture
                    .runAsync(() -> vorDmeList.forEach(vorDme -> addNavAidToMap(vorDme)));
            CompletableFuture<Void> vorTacFuture = CompletableFuture
                    .runAsync(() -> vorTacList.forEach(vorTac -> addNavAidToMap(vorTac)));
            CompletableFuture.allOf(ndbFuture, ndbDmeFuture, vorFuture, vorDmeFuture, vorTacFuture).join();
        });
    }

    private synchronized void addNavAidToMap(NavAid navAid) {
        if (!navAidMap.containsKey(navAid.getId())) {
            List<NavAid> newList = new ArrayList<>(1);
            newList.add(navAid);
            navAidMap.put(navAid.getId(), newList);
            return;
        }
        navAidMap.get(navAid.getId()).add(navAid);
    }

    private CompletableFuture<Void> addFixsToMap(List<Fix> fixList) {
        return CompletableFuture.runAsync(() -> {
            fixList.forEach(fix -> {
                if (!fixMap.containsKey(fix.getId())) {
                    List<Fix> newList = new ArrayList<>(1);
                    newList.add(fix);
                    fixMap.put(fix.getId(), newList);
                    return;
                }
                fixMap.get(fix.getId()).add(fix);
            });
        });
    }

    private void findIntersections(List<AirwaySegment> segmentList) {
        Set<Intersection> intersectionSet = new HashSet<>();

        segmentList.parallelStream().forEach(segment -> {
            boolean foundFirst = false;
            boolean foundSecond = false;
            Intersection firstIntersection;
            Intersection secondIntersection;

            if (navAidMap.containsKey(segment.getStartId())) {
                List<NavAid> navAidList = navAidMap.get(segment.getStartId());
                for (NavAid navAid : navAidList) {
                    if (navAid.getId().equals(segment.getStartId())
                            && navAid.getCoordinates().equals(segment.getStartCoordinates())) {
                        foundFirst = true;
                        break;
                    }
                }
            }
            if (navAidMap.containsKey(segment.getEndId())) {
                List<NavAid> navAidList = navAidMap.get(segment.getEndId());
                for (NavAid navAid : navAidList) {
                    if (navAid.getId().equals(segment.getEndId())
                            && navAid.getCoordinates().equals(segment.getEndCoordinates())) {
                        foundSecond = true;
                        break;
                    }
                }
            }

            if (!foundFirst && fixMap.containsKey(segment.getStartId())) {
                List<Fix> fixList = fixMap.get(segment.getStartId());
                for (Fix fix : fixList) {
                    if (fix.getId().equals(segment.getStartId())
                            && fix.getCoordinates().equals(segment.getStartCoordinates())) {
                        foundFirst = true;
                        break;
                    }
                }
            }
            if (!foundSecond && fixMap.containsKey(segment.getEndId())) {
                List<Fix> fixList = fixMap.get(segment.getEndId());
                for (Fix fix : fixList) {
                    if (fix.getId().equals(segment.getEndId())
                            && fix.getCoordinates().equals(segment.getEndCoordinates())) {
                        foundSecond = true;
                        break;
                    }
                }
            }

            if (!foundFirst) {
                firstIntersection = new Intersection(segment.getStartId(), segment.getStartCoordinates());
                synchronized (intersectionSet) {
                    intersectionSet.add(firstIntersection);
                }
            }
            if (!foundSecond) {
                secondIntersection = new Intersection(segment.getEndId(), segment.getEndCoordinates());
                synchronized (intersectionSet) {
                    intersectionSet.add(secondIntersection);
                }
            }
        });

        intersectionSet.forEach(intersection -> {
            if (!intersectionMap.containsKey(intersection.getId())) {
                List<Intersection> newList = new ArrayList<>(1);
                newList.add(intersection);
                intersectionMap.put(intersection.getId(), newList);
            } else
                intersectionMap.get(intersection.getId()).add(intersection);
        });
    }

    /***********************
     * DATA GETTER SECTION *
     ***********************/

    public Map<? extends String, ? extends Port> getPortMap() {
        return portMap;
    }

    public Map<? extends String, ? extends List<? extends NavAid>> getNavAidMap() {
        return navAidMap;
    }

    public Map<? extends String, ? extends List<? extends Fix>> getFixMap() {
        return fixMap;
    }

    public Map<? extends String, ? extends List<? extends Intersection>> getIntersectionMap() {
        return intersectionMap;
    }

    public List<? extends AirwaySegment> getSegmentList() {
        return segmentList;
    }

    public Map<? extends String, ? extends Procedure> getProcedureMap() {
        return procedureMap;
    }

    public Map<String, String> getIcaoMacroAreasMap() {
        return icaoMacroAreasMap;
    }

    public Map<String, String> getIcaoCountryPrefixesMap() {
        return icaoCountryPrefixesMap;
    }

    /**********************************
     * OTHER PORT DATA GETTER METHODS *
     **********************************/

    public boolean checkIfIcaoExists(String icao) {
        if (icao == null)
            return false;
        return portMap.containsKey(icao);
    }

    public Optional<Port> getPort(String icao) {
        Objects.requireNonNull(icao, "icao can't be null");
        if (icao.isBlank() || !portMap.containsKey(icao))
            return Optional.empty();
        return Optional.of(portMap.get(icao));
    }

    public Optional<String> getAirportName(String icao) {
        Objects.requireNonNull(icao, "icao can't be null");
        if (icao.isBlank() || !portMap.containsKey(icao))
            return Optional.empty();
        return Optional.of(portMap.get(icao).getName());
    }

    public boolean checkIfLandingZoneExists(String icao, String designation) {
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(designation, "designation can't be null");

        if (icao.isBlank() || !portMap.containsKey(icao))
            return false;
        if (designation.isBlank())
            return false;

        Port port = portMap.get(icao);
        List<String> resultList = new ArrayList<>();

        resultList.addAll(port.getLandRnwList()
                .stream()
                .filter(lndz -> lndz.getDesignation().equals(designation))
                .map(lndz -> lndz.getDesignation())
                .toList());
        resultList.addAll(port.getHelipadList()
                .stream()
                .filter(lndz -> lndz.getDesignation().equals(designation))
                .map(lndz -> lndz.getDesignation())
                .toList());
        resultList.addAll(port.getWaterRnwlist()
                .stream()
                .filter(lndz -> lndz.getDesignation().equals(designation))
                .map(lndz -> lndz.getDesignation())
                .toList());

        return resultList.isEmpty() ? false : true;
    }

    public List<String> getLandingZoneIdByIcao(String icao) {
        Port port;

        if (icao == null || icao.isBlank() || !portMap.containsKey(icao))
            return List.of();

        port = portMap.get(icao);
        return Stream.of(
                port.getLandRnwList().stream().map(LandRunway::getDesignation),
                port.getHelipadList().stream().map(Helipad::getDesignation),
                port.getWaterRnwlist().stream().map(WaterRunway::getDesignation))
                .flatMap(Function.identity())
                .toList();
    }

    public List<LandingZone> getLandingZoneList(String icao) {
        Port port;
        List<LandingZone> landingZones = new ArrayList<>();

        if (icao == null || !portMap.containsKey(icao))
            return List.of();

        port = portMap.get(icao);
        landingZones.addAll(port.getLandRnwList());
        landingZones.addAll(port.getHelipadList());
        landingZones.addAll(port.getWaterRnwlist());

        return List.copyOf(landingZones);
    }

    public Optional<LandingZone> getLandingZone(String icao, String designation) {
        Port port;
        List<LandingZone> allZones;

        if (icao == null || designation == null || !portMap.containsKey(icao))
            return Optional.empty();

        port = portMap.get(icao);
        allZones = new ArrayList<>();
        allZones.addAll(port.getLandRnwList());
        allZones.addAll(port.getHelipadList());
        allZones.addAll(port.getWaterRnwlist());

        return allZones.stream()
                .filter(lndz -> lndz.getDesignation().equalsIgnoreCase(designation))
                .findFirst();
    }

    public Optional<String> getAirway(MapPoint point_1, MapPoint point_2) {
        Objects.requireNonNull(point_1, "point_1 can't be null");
        Objects.requireNonNull(point_2, "point_2 can't be null");

        Optional<AirwaySegment> segmentId = segmentList.parallelStream()
                .filter(segment -> (segment.getStartId().equals(point_1.getId())
                        && segment.getStartCoordinates().equals(point_1.getCoordinates())
                        && segment.getEndId().equals(point_2.getId())
                        && segment.getEndCoordinates().equals(point_2.getCoordinates()))
                        || (segment.getStartId().equals(point_2.getId())
                                && segment.getStartCoordinates().equals(point_2.getCoordinates())
                                && segment.getEndId().equals(point_1.getId())
                                && segment.getEndCoordinates().equals(point_1.getCoordinates())))
                .findFirst();

        if (segmentId.isPresent())
            return Optional.of(segmentId.get().getSegmentId());
        else
            return Optional.empty();
    }

    /***************************************
     * OTHER PROCEDURE DATA GETTER METHODS *
     ***************************************/

    public boolean checkIfProcedureExists(String icao) {
        if (icao == null)
            return false;
        return procedureMap.containsKey(icao);
    }

    public Optional<Procedure> getProcedure(String icao) {
        if (icao == null)
            return Optional.empty();
        return procedureMap.containsKey(icao) ? Optional.ofNullable(procedureMap.get(icao)) : Optional.empty();
    }

    public List<Sid> getSidList(String icao) {
        if (icao == null)
            return List.of();
        return procedureMap.containsKey(icao) ? procedureMap.get(icao).getSidList() : List.of();
    }

    public Optional<SidTransition> getSidTransition(Sid sid, String sidTransitionId) {
        if (sid == null || sidTransitionId == null)
            return Optional.empty();
        return sid.getSidTransitionList() == null ? Optional.empty()
                : sid.getSidTransitionList().stream()
                        .filter(sidTr -> sidTr.getName().equalsIgnoreCase(sidTransitionId))
                        .findFirst();
    }

    public Optional<Sid> getSid(String icao, String sidName) {
        if (icao == null || sidName == null)
            return Optional.empty();
        return getSidList(icao).stream().filter(sid -> sid.getName().equals(sidName)).findFirst();
    }

    public List<Star> getStarList(String icao) {
        if (icao == null)
            return List.of();
        return procedureMap.containsKey(icao) ? procedureMap.get(icao).getStarList() : List.of();
    }

    public Optional<StarTransition> getStarTransition(Star star, String starTransitionId) {
        if (star == null || starTransitionId == null)
            return Optional.empty();
        return star.getStarTransitionList() == null ? Optional.empty()
                : star.getStarTransitionList().stream()
                        .filter(starTr -> starTr.getName().equalsIgnoreCase(starTransitionId))
                        .findFirst();
    }

    public Optional<Star> getStar(String icao, String starName) {
        if (icao == null || starName == null)
            return Optional.empty();
        return getStarList(icao).stream().filter(star -> star.getName().equals(starName)).findFirst();
    }

    public List<Approach> getApproachList(String icao) {
        if (icao == null)
            return List.of();
        return procedureMap.containsKey(icao) ? procedureMap.get(icao).getApproachList() : List.of();
    }

    public Optional<Approach> getApproach(String icao, String approachName) {
        if (icao == null || approachName == null)
            return Optional.empty();
        return getApproachList(icao).stream().filter(approach -> approach.getName().equals(approachName)).findFirst();
    }

    public Optional<ApproachTransition> getApproachTransition(Approach approach, String approachTransitionId) {
        if (approach == null || approachTransitionId == null)
            return Optional.empty();
        return approach.getApproachTransitionList() == null ? Optional.empty()
                : approach.getApproachTransitionList().stream()
                        .filter(appTr -> appTr.getName().equalsIgnoreCase(approachTransitionId))
                        .findFirst();
    }

    /*****************
     * PLANE SECTION *
     *****************/

    public List<String> getPlaneModelList() {
        return planeList.stream().map(Plane::getModel).toList();
    }

    public Optional<Plane> getPlane(String model) {
        if (model == null)
            return Optional.empty();
        return planeList.stream().filter(plane -> plane.getModel().equals(model)).findFirst();
    }

    /*************************
     * SEARCH METHOD SECTION *
     *************************/

    public List<? extends Port> searchPort(String query) {
        if (query == null || query.isBlank())
            return List.of();

        query = query.toLowerCase();

        List<Port> resultList = new ArrayList<>();
        String startRegEx = "^" + query + ".*";
        String midRegEx = ".+" + query + ".*";

        resultList.addAll(portMap.entrySet()
                .stream()
                .filter(e -> e.getKey().toLowerCase().matches(startRegEx))
                .map(e -> e.getValue())
                .toList());
        resultList.addAll(portMap.entrySet()
                .stream()
                .filter(e -> e.getValue().getName().toLowerCase().matches(startRegEx))
                .map(e -> e.getValue())
                .toList());
        resultList.addAll(portMap.entrySet()
                .stream()
                .filter(e -> e.getKey().toLowerCase().matches(midRegEx))
                .map(e -> e.getValue())
                .toList());
        resultList.addAll(portMap.entrySet()
                .stream()
                .filter(e -> e.getValue().getName().toLowerCase().matches(midRegEx))
                .map(e -> e.getValue())
                .toList());

        return List.copyOf(resultList);
    }

    public List<? extends NavAid> getNavAids(String id) {
        return navAidMap.getOrDefault(id, List.of());
    }

    public List<? extends NavAid> getNavAids(Coordinates coordinates, int range) {
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (range <= 0)
            throw new IllegalArgumentException("range can't be zero or negative");

        return navAidMap.values().stream()
                .flatMap(navAids -> navAids.stream())
                .filter(navAid -> EarthMath.distVincentyNm(coordinates, navAid.getCoordinates()) <= range)
                .toList();
    }

    public List<? extends NavAid> getNavAid(String id, Coordinates refCoordinates) {
        Objects.requireNonNull(refCoordinates, "refCoordinates can't be null");
        if (id == null || !navAidMap.containsKey(id))
            return List.of();
        return navAidMap.get(id).stream().filter(navAid -> navAid.getCoordinates().equals(refCoordinates)).toList();
    }

    public List<? extends Fix> getFix(String id) {
        return fixMap.getOrDefault(id, List.of());
    }

    public List<? extends Fix> getFix(Coordinates coordinates, int range) {
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (range <= 0)
            throw new IllegalArgumentException("range can't be zero or negative");

        return fixMap.values().stream()
                .flatMap(fixes -> fixes.stream())
                .filter(fix -> EarthMath.distVincentyNm(coordinates, fix.getCoordinates()) <= range)
                .toList();
    }

    public List<? extends Fix> getFix(String id, Coordinates refCoordinates) {
        Objects.requireNonNull(refCoordinates, "refCoordinates can't be null");
        if (id == null || !fixMap.containsKey(id))
            return List.of();
        return fixMap.get(id).stream().filter(fix -> fix.getCoordinates().equals(refCoordinates)).toList();
    }

    public List<? extends Intersection> getIntersection(String id) {
        return intersectionMap.getOrDefault(id, List.of());
    }

    public List<? extends Intersection> getIntersection(Coordinates coordinates, int range) {
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (range <= 0)
            throw new IllegalArgumentException("range can't be zero or negative");

        return intersectionMap.values().stream()
                .flatMap(intersections -> intersections.stream())
                .filter(intersection -> EarthMath.distVincentyNm(coordinates, intersection.getCoordinates()) <= range)
                .toList();
    }

    public List<? extends Intersection> getIntersection(String id, Coordinates refCoordinates) {
        Objects.requireNonNull(refCoordinates, "refCoordinates can't be null");
        if (id == null || !intersectionMap.containsKey(id))
            return List.of();
        return intersectionMap.get(id).stream().filter(i -> i.getCoordinates().equals(refCoordinates)).toList();
    }

    public List<? extends MapPoint> getPoints(String id) {
        List<MapPoint> allPoints;

        if (id == null)
            return List.of();

        allPoints = new ArrayList<>();
        if (portMap.containsKey(id))
            allPoints.add(portMap.get(id));
        if (navAidMap.containsKey(id))
            allPoints.addAll(navAidMap.get(id));
        if (fixMap.containsKey(id))
            allPoints.addAll(fixMap.get(id));
        if (intersectionMap.containsKey(id))
            allPoints.addAll(intersectionMap.get(id));

        return List.copyOf(allPoints);
    }

    public List<? extends MapPoint> getPoints(Coordinates coordinates, int range) {
        Objects.requireNonNull(coordinates, "coordinates can't be null");

        if (range <= 0)
            throw new IllegalArgumentException("range can't be zero or negative");

        return Stream.concat(
                portMap.values().stream(),
                Stream.of(navAidMap, fixMap, intersectionMap)
                        .flatMap(map -> map.values().stream())
                        .flatMap(List::stream))
                .filter(point -> EarthMath.distVincentyNm(coordinates, point.getCoordinates()) <= range)
                .toList();
    }

    public List<? extends AirwaySegment> getSegmentListById(String id) {
        return segmentList.stream().filter(seg -> seg.getSegmentId().equals(id)).toList();
    }

    public List<? extends MapPoint> search(String searchKey) {
        if (searchKey == null || searchKey.isBlank())
            return List.of();

        List<MapPoint> allPoints = new ArrayList<>();
        String startRegEx = "^" + searchKey + ".*";
        String midRegEx = ".+" + searchKey + ".*";

        searchKey = searchKey.toLowerCase();

        allPoints.addAll(portMap.values().stream()
                .filter(port -> port.getIcao().toLowerCase().matches(startRegEx)
                        || port.getName().toLowerCase().matches(startRegEx))
                .toList());
        allPoints.addAll(portMap.values().stream()
                .filter(port -> port.getIcao().toLowerCase().matches(midRegEx)
                        || port.getName().toLowerCase().matches(midRegEx))
                .toList());
        allPoints.addAll(Stream.of(navAidMap, fixMap, intersectionMap)
                .flatMap(map -> map.values().stream())
                .flatMap(points -> points.stream())
                .filter(point -> point.getId().toLowerCase().matches(startRegEx))
                .toList());
        allPoints.addAll(Stream.of(navAidMap, fixMap, intersectionMap)
                .flatMap(map -> map.values().stream())
                .flatMap(points -> points.stream())
                .filter(point -> point.getId().toLowerCase().matches(midRegEx))
                .toList());

        return List.copyOf(allPoints);
    }

    /******************
     * ICAO AREA DATA *
     ******************/

    public Optional<String> getMacroAreaByCode(String areaCode) {
        return Optional.ofNullable(icaoMacroAreasMap.get(areaCode));
    }

    public Optional<String> getCountryByPrefixes(String prefixCode) {
        return Optional.ofNullable(icaoCountryPrefixesMap.get(prefixCode));
    }

    public List<? extends Port> getPortsByIcaoMacroArea(String areaCode) {
        if (areaCode == null || !icaoMacroAreasMap.containsKey(areaCode))
            return List.of();
        return portMap.entrySet()
                .stream()
                .filter(e -> e.getKey().matches("^" + areaCode))
                .map(e -> e.getValue())
                .toList();
    }

    public List<? extends Port> getPortsByCountryPrefixArea(String prefixCode) {
        if (prefixCode == null || !icaoCountryPrefixesMap.containsKey(prefixCode))
            return List.of();
        return portMap.entrySet()
                .stream()
                .filter(e -> e.getKey().matches("^" + prefixCode))
                .map(e -> e.getValue())
                .toList();
    }

    /*********************
     * EXCEPTION SECTION *
     *********************/

    public class DataManagerNotInitialized extends RuntimeException {
        public DataManagerNotInitialized() {
            super();
        }

        public DataManagerNotInitialized(String message) {
            super(message);
        }
    }

}
