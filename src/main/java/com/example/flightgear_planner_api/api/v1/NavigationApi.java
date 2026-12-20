package com.example.flightgear_planner_api.api.v1;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.RunwayTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach.ApproachTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid.SidTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star.StarTransition;
import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.api.v1.exceptions.ParseException;
import com.example.flightgear_planner_api.dto.FlightplanDTO;
import com.example.flightgear_planner_api.dto.PathSearchRequestDTO;
import com.example.flightgear_planner_api.flightplan.Flightplan;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.FlightUtilities;
import com.example.flightgear_planner_api.utilities.NavCalculator;
import com.example.flightgear_planner_api.utilities.NavCalculator.PathAlgorithm;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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
        log.info("[PATH ALGORITHMS LIST REQUEST]");
        return ResponseEntity.ok(List.of(NavCalculator.PathAlgorithm.values()));
    }

    @GetMapping("/seg")
    public ResponseEntity<List<AirwaySegmentType>> getSegmentTypes() {
        log.info("[AIRWAY SEGMENT TYPE LIST REQUEST]");
        return ResponseEntity.ok(List.of(AirwaySegmentType.values()));
    }

    @PostMapping(consumes = { "application/json" })
    public ResponseEntity<FlightplanDTO> getRoute(@RequestBody PathSearchRequestDTO request) {
        log.info("[PATH SEARCH REQUEST]\n{}", request.toString());

        // Information retrieval section

        Port depPort = dataManager.getPort(request.icaoDep()).orElse(null);
        Port arrPort = dataManager.getPort(request.icaoArr()).orElse(null);

        if (depPort == null || arrPort == null)
            return ResponseEntity.badRequest().build();

        Optional<LandingZone> depLndz = dataManager.getLandingZone(depPort.getIcao(), request.depLnz());
        Optional<Sid> sid = dataManager.getSid(depPort.getIcao(), request.sid());
        Optional<SidTransition> sidTr = dataManager.getSidTransition(sid.orElse(null), request.sidTr());
        Optional<RunwayTransition> sidRnwTransition = sid.isEmpty() ? Optional.empty()
                : sid.get().getRunwayTransitionList().stream()
                        .filter(tr -> tr.getRunway().equals(depLndz.get().getDesignation())).findFirst();

        Optional<LandingZone> arrLndz = dataManager.getLandingZone(arrPort.getIcao(), request.arrLnz());
        Optional<Star> star = dataManager.getStar(arrPort.getIcao(), request.star());
        Optional<StarTransition> starTr = dataManager.getStarTransition(star.orElse(null), request.starTr());
        Optional<RunwayTransition> starRnwTransition = star.isEmpty() ? Optional.empty()
                : star.get().getRunwayTransitionList().stream()
                        .filter(tr -> tr.getRunway().equals(arrLndz.get().getDesignation())).findFirst();
        Optional<Approach> app = dataManager.getApproach(arrPort.getIcao(), request.approach());
        Optional<ApproachTransition> appTr = dataManager.getApproachTransition(app.orElse(null), request.approachTr());

        List<MapPoint> reservedPoints = new ArrayList<>();

        // Settings section

        AirwaySegmentType type;
        PathAlgorithm algo;
        boolean withProfile = !(request.speed().isBlank() && request.altitude().isBlank());

        try {
            type = AirwaySegmentType.valueOf(request.airwayType());
            algo = PathAlgorithm.valueOf(request.pathAlgorithm());
        } catch (IllegalArgumentException | NullPointerException e) {
            return ResponseEntity.badRequest().build();
        }

        // It serves to ensure that the SID, STAR, and Approach waypoints do not
        // overlap.
        if (sid.isPresent())
            reservedPoints.addAll(sid.get().getWaypointList());
        if (sidTr.isPresent())
            reservedPoints.addAll(sidTr.get().getWaypointList());
        if (sidRnwTransition.isPresent())
            reservedPoints.addAll(sidRnwTransition.get().getWaypointList());
        if (star.isPresent())
            reservedPoints.addAll(star.get().getWaypointList());
        if (starTr.isPresent())
            reservedPoints.addAll(starTr.get().getWaypointList());
        if (starRnwTransition.isPresent())
            reservedPoints.addAll(starRnwTransition.get().getWaypointList());
        if (app.isPresent())
            reservedPoints.addAll(app.get().getWaypointList());
        if (appTr.isPresent())
            reservedPoints.addAll(appTr.get().getWaypointList());

        // Flightplan generation secition

        Flightplan fp = Flightplan.builder(dataManager, navCalculator)
                .from(depPort)
                .addFromLndZone(depLndz.orElse(null))
                .addSidRunwayTransition(sidRnwTransition.orElse(null))
                .addSid(sid.orElse(null))
                .addSidTransition(sidTr.orElse(null))
                .to(arrPort)
                .addToLndZone(arrLndz.orElse(null))
                .addStarTransition(starTr.orElse(null))
                .addStar(star.orElse(null))
                .addStarRunwayTransition(starRnwTransition.orElse(null))
                .addApproachTransition(appTr.orElse(null))
                .addApproach(app.orElse(null))
                .setAirwaySegmentType(type)
                .setPathAlgorithm(algo)
                .setReservedPoints(reservedPoints)
                .build();

        if (fp == null)
            return ResponseEntity.notFound().build(); // Non fa scattare route not found nella web ui.

        if (withProfile) {
            int[] parseResult = parseProfileData(
                    request.altitude(),
                    request.speed(),
                    request.climbRate(),
                    request.descendRatio());

            if (parseResult.length == 0)
                return ResponseEntity.badRequest().build();

            try {
                Flightplan.FlightPlanUtils.setCruiseProfile(fp, dataManager,
                        parseResult[0], parseResult[1],
                        parseResult[2], parseResult[3]);
                return ResponseEntity.ok(Flightplan.FlightPlanUtils.toDTO(fp,
                        parseResult[0], parseResult[1],
                        parseResult[2], parseResult[3]));
            } catch (ParserConfigurationException | TransformerException e) {
                throw new ParseException("Problem while creating the XML flight plan.");
            }
        }

        // Return data section

        FlightplanDTO dto;
        try {
            dto = Flightplan.FlightPlanUtils.toDTO(fp, 0, 0, 0, 0);
            return ResponseEntity.ok(dto);
        } catch (ParserConfigurationException | TransformerException e) {
            throw new ParseException("Problem while creating the XML flight plan.");
        }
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
