package com.example.flightgear_planner_api.api.v1;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.dto.FlightplanDTO;
import com.example.flightgear_planner_api.dto.PathSearchRequestDTO;
import com.example.flightgear_planner_api.flightplan.Flightplan;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.FlightUtilities;
import com.example.flightgear_planner_api.utilities.NavCalculator;
import com.example.flightgear_planner_api.utilities.NavCalculator.PathAlgorithm;

import java.util.List;
import java.util.Objects;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController
@RequestMapping("/api/v1/nav")
public class NavigationApi {

    private static final Logger log = LoggerFactory.getLogger(NavigationApi.class);

    private final NavCalculator navCalculator;
    private final AirDataManager dataManager;

    public NavigationApi(NavCalculator navCalculator, AirDataManager dataManager) {
        this.navCalculator = Objects.requireNonNull(navCalculator, "navCalculator can't be null");
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/algo")
    public ResponseEntity<List<PathAlgorithm>> getAlogorithms() {
        List<PathAlgorithm> algoList = List.of(NavCalculator.PathAlgorithm.values());
        return ResponseEntity.ok(algoList);
    }

    @GetMapping("/seg")
    public ResponseEntity<List<AirwaySegmentType>> getSegmentTypes() {
        List<AirwaySegmentType> segTypeList = List.of(AirwaySegmentType.values());
        return ResponseEntity.ok(segTypeList);
    }

    @PostMapping(consumes = { "application/json" })
    public ResponseEntity<FlightplanDTO> getRoute(@RequestBody PathSearchRequestDTO request) {
        log.info("[PATH SEARCH REQUEST] {}", request.toString());

        boolean checkIcaos = dataManager.checkIfIcaoExists(request.icaoDep())
                && dataManager.checkIfIcaoExists(request.icaoArr());
        boolean withProfile = !(request.speed().isBlank() && request.altitude().isBlank());
        List<MapPoint> route;
        Flightplan flightplan;

        if (!checkIcaos)
            return ResponseEntity.badRequest().build();

        if ((!request.speed().isBlank() && request.altitude().isBlank())
                || (request.speed().isBlank() && !request.altitude().isBlank()))
            return ResponseEntity.badRequest().build();

        try {
            route = navCalculator.generateRoute(
                    request.icaoDep(),
                    request.depLnz(),
                    request.sid(),
                    request.sidTr(),
                    request.icaoArr(),
                    request.arrLnz(),
                    request.star(),
                    request.starTr(),
                    request.approach(),
                    request.approachTr(),
                    request.airwayType(),
                    request.pathAlgorithm());

            if (route.isEmpty())
                return ResponseEntity.notFound().build();

            flightplan = new Flightplan.Builder()
                    .from(request.icaoDep())
                    .sid(request.sid())
                    .sidTransition(request.sidTr())
                    .star(request.star())
                    .starTransition(request.starTr())
                    .approach(request.approach())
                    .approachTransition(request.approachTr())
                    .to(request.icaoArr())
                    .waypoints(Flightplan.FlightplanUtils.createWaypointList(dataManager, route))
                    .build();

            if (withProfile) {
                int[] parseResult = parseProfileData(
                        request.altitude(),
                        request.speed(),
                        request.climbRate(),
                        request.descendRatio());

                if (parseResult.length == 0)
                    return ResponseEntity.badRequest().build();

                Flightplan.FlightplanUtils.setCruiseProfile(flightplan, dataManager, parseResult[0], parseResult[1],
                        parseResult[2], parseResult[3]);
                return ResponseEntity.ok(Flightplan.FlightplanUtils.toDTO(flightplan, parseResult[0], parseResult[1],
                        parseResult[2], parseResult[3]));
            }

            return ResponseEntity.ok(Flightplan.FlightplanUtils.toDTO(flightplan, 0, 0, 0, 0));
        } catch (ParserConfigurationException | TransformerException e) {
            log.error(e.toString());
        }

        return ResponseEntity.status(500).build();
    }

    private int[] parseProfileData(String cruiseAltitude, String cruiseSpeed, String climbRatio,
            String descendRatio) {
        long emptyStrings;
        int tasSpeed = 0;
        int ftAltitude = 0;
        int ftClimb = 0;
        int ftDescend = 0;

        emptyStrings = List.of(cruiseSpeed, cruiseAltitude, climbRatio, descendRatio)
                .stream()
                .filter(value -> value != null && value.isBlank())
                .count();

        if (emptyStrings == 4)
            return new int[] {};

        if (!cruiseAltitude.matches("^(?:[1-9][0-9]{2,}|FL[0-9]+)$"))
            return new int[] {};
        ftAltitude = FlightUtilities.parseAltitudeFt(cruiseAltitude);

        if (!(cruiseSpeed.matches("^[1-9][0-9]+$") || cruiseSpeed.matches("^[0-9].[0-9]+$")))
            return new int[] {};
        if (cruiseSpeed.matches("^[1-9][0-9]+$"))
            tasSpeed = FlightUtilities.parseTasSpeed(cruiseSpeed);
        else
            tasSpeed = FlightUtilities.parseMachToTasSpeed(cruiseSpeed, ftAltitude);

        if (climbRatio.matches("^[1-9][0-9]{2,}$"))
            ftClimb = Integer.parseInt(climbRatio);
        else if (!climbRatio.isBlank())
            return new int[] {};

        if (descendRatio.matches("^[1-9][0-9]{2,}$"))
            ftDescend = Integer.parseInt(descendRatio);
        else if (!descendRatio.isBlank())
            return new int[] {};

        return new int[] { tasSpeed, ftAltitude, ftClimb, ftDescend };
    }

}
