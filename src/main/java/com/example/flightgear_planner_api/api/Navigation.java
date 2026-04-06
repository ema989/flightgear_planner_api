package com.example.flightgear_planner_api.api;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.dto.PathSearchRequestDTO;
import com.example.flightgear_planner_api.flightplan.Flightplan;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.NavCalculator;
import com.example.flightgear_planner_api.utilities.NavCalculator.PathAlgorithm;
import com.example.flightgear_planner_api.utilities.NavCalculator.Route;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
public class Navigation {

    private static final Logger log = LoggerFactory.getLogger(Navigation.class);

    private final NavCalculator navCalculator;
    private final AirDataManager dataManager;

    public Navigation(NavCalculator navCalculator, AirDataManager dataManager) {
        this.navCalculator = Objects.requireNonNull(navCalculator, "navCalculator can't be null");
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/nav/algo")
    public ResponseEntity<List<PathAlgorithm>> getAlogorithms() {
        List<PathAlgorithm> algoList = List.of(NavCalculator.PathAlgorithm.values());
        return ResponseEntity.ok(algoList);
    }

    @GetMapping("/nav/seg")
    public ResponseEntity<List<AirwaySegmentType>> getSegmentTypes() {
        List<AirwaySegmentType> segTypeList = List.of(AirwaySegmentType.values());
        return ResponseEntity.ok(segTypeList);
    }

    @PostMapping(value = "/nav", consumes = { "application/json" })
    public ResponseEntity<Flightplan> getRoute(@RequestBody PathSearchRequestDTO request) {
        log.info("[PATH SEARCH REQUEST] {}", request.toString());

        Optional<Route> route = navCalculator.generateRoute(request.icaoDep, request.depLnz,
                request.sid, request.sidTr, request.icaoArr, request.arrLnz, request.star,
                request.starTr, request.approach, request.approachTr, request.airwayType,
                request.pathAlgorithm);

        if (route.isEmpty())
            return ResponseEntity.notFound().build();

        Flightplan plan = new Flightplan(dataManager, route.get());

        return ResponseEntity.ok(plan);
    }

}
