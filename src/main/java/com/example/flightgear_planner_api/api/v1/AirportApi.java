package com.example.flightgear_planner_api.api.v1;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.air_data.interfaces.LandingZone;
import com.example.flightgear_planner_api.api.v1.custom_validators.IcaoCode;
import com.example.flightgear_planner_api.api.v1.custom_validators.LndZone;
import com.example.flightgear_planner_api.dto.PortDenominationDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/ports")
@Validated
public class AirportApi {

    private final AirDataManager dataManager;

    public AirportApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    private enum SortBy {
        icao,
        name
    }

    /***** Port section *****/

    @GetMapping
    public ResponseEntity<List<PortDenominationDTO>> getPortDenominations(
            @RequestParam(required = false) SortBy sortBy) {
        if (sortBy == null)
            return ResponseEntity.ok(dataManager.getPortMap()
                    .entrySet()
                    .stream()
                    .map(entry -> new PortDenominationDTO(entry.getKey(), entry.getValue().getName()))
                    .toList());

        Comparator<PortDenominationDTO> comp = switch (sortBy) {
            case icao -> (p0, p1) -> p0.icao().compareTo(p1.icao());
            case name -> (p0, p1) -> p0.name().compareTo(p1.name());
            default -> null;
        };

        return ResponseEntity.ok(dataManager.getPortMap()
                .entrySet()
                .stream()
                .map(entry -> new PortDenominationDTO(entry.getKey(), entry.getValue().getName()))
                .sorted(comp)
                .toList());
    }

    @GetMapping("/{ICAO}")
    public ResponseEntity<Port> getAirportInfo(@PathVariable @IcaoCode String ICAO) {
        return dataManager.getPort(ICAO).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/lnd-zones")
    public ResponseEntity<List<LandingZone>> getLandingZones(@PathVariable @IcaoCode String ICAO) {
        List<LandingZone> landingZones = dataManager.getLandingZoneList(ICAO);

        return landingZones.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(landingZones);
    }

    @GetMapping("/{ICAO}/lnd-zones/{designation}")
    public ResponseEntity<LandingZone> getLandingZone(@PathVariable @IcaoCode String ICAO,
            @PathVariable @LndZone String designation) {
        return dataManager.getLandingZone(ICAO, designation)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/lnd-zones/designations")
    public ResponseEntity<List<String>> getLandingZoneDesignations(@PathVariable @IcaoCode String ICAO) {
        List<String> idList = dataManager.getLandingZoneIdByIcao(ICAO);
        return idList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(idList);
    }

    /***** Procedure section *****/

    @GetMapping("/available-procedures")
    public ResponseEntity<List<String>> getAvailableProcedures() {
        return ResponseEntity.ok(dataManager.getProcedureMap().keySet().stream().map(String::new).sorted().toList());
    }

    @GetMapping("/{ICAO}/procedures")
    public ResponseEntity<Procedure> getProceduresByIcao(@PathVariable @IcaoCode String ICAO) {
        return dataManager.getProcedure(ICAO).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /***** Sid section *****/

    @GetMapping("/{ICAO}/procedures/sid/names")
    public ResponseEntity<List<String>> getSidDenominationList(@PathVariable @IcaoCode String ICAO,
            @RequestParam String rnw) {
        List<String> sidList = dataManager.getSidList(ICAO).stream()
                .filter(sid -> sid.getRunways().contains(rnw) || sid.getRunways().contains("All")
                        || sid.getRunways().isEmpty())
                .map(sid -> sid.getName()).toList();

        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    @GetMapping("/{ICAO}/procedures/sid/{sid}/trans-names")
    public ResponseEntity<List<String>> getSidTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String sid) {
        Optional<Sid> result = dataManager.getSid(ICAO, sid);
        List<String> sidTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        sidTrList = result.get().getSidTransitionList().stream().map(sidTr -> sidTr.getName()).toList();

        return sidTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidTrList);
    }

    @GetMapping("/{ICAO}/procedures/sid/{sid}")
    public ResponseEntity<Sid> getSid(@PathVariable @IcaoCode String ICAO, @PathVariable String sid) {
        return dataManager.getSid(ICAO, sid).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/sid")
    public ResponseEntity<List<Sid>> getSidList(@PathVariable @IcaoCode String ICAO) {
        List<Sid> sidList = dataManager.getSidList(ICAO);
        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    /***** Star section *****/

    @GetMapping("/{ICAO}/procedures/star/names")
    public ResponseEntity<List<String>> getStarDenominationList(@PathVariable @IcaoCode String ICAO,
            @RequestParam String rnw) {
        List<String> starList = dataManager.getStarList(ICAO).stream()
                .filter(star -> star.getRunways().contains(rnw) || star.getRunways().contains("All")
                        || star.getRunways().isEmpty())
                .map(star -> star.getName()).toList();

        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    @GetMapping("/{ICAO}/procedures/star/{star}/trans-names")
    public ResponseEntity<List<String>> getStarTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String star) {
        Optional<Star> result = dataManager.getStar(ICAO, star);
        List<String> starTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        starTrList = result.get().getStarTransitionList().stream().map(starTr -> starTr.getName()).toList();

        return starTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starTrList);
    }

    @GetMapping("/{ICAO}/procedures/star/{star}")
    public ResponseEntity<Star> getStar(@PathVariable @IcaoCode String ICAO, @PathVariable String star) {
        return dataManager.getStar(ICAO, star).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/star")
    public ResponseEntity<List<Star>> getStarList(@PathVariable @IcaoCode String ICAO) {
        List<Star> starList = dataManager.getStarList(ICAO);
        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    /***** Approach section *****/

    @GetMapping("/{ICAO}/procedures/approach/names")
    public ResponseEntity<List<String>> getApproachDenominationList(@PathVariable @IcaoCode String ICAO) {
        List<String> appList = dataManager.getApproachList(ICAO).stream().map(app -> app.getName()).toList();

        return appList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appList);
    }

    @GetMapping("/{ICAO}/procedures/approach/{approach}/trans-names")
    public ResponseEntity<List<String>> getApproachTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String approach) {
        Optional<Approach> result = dataManager.getApproach(ICAO, approach);
        List<String> appTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        appTrList = result.get().getApproachTransitionList().stream().map(appTr -> appTr.getName()).toList();

        return appTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appTrList);
    }

    @GetMapping("/{ICAO}/procedures/approach/{approach}")
    public ResponseEntity<Approach> getApproach(@PathVariable @IcaoCode String ICAO, @PathVariable String approach) {
        return dataManager.getApproach(ICAO, approach).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/approach")
    public ResponseEntity<List<Approach>> getApproachList(@PathVariable @IcaoCode String ICAO) {
        List<Approach> approachList = dataManager.getApproachList(ICAO);
        return approachList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(approachList);
    }

}
