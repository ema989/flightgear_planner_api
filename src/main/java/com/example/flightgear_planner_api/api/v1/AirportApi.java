package com.example.flightgear_planner_api.api.v1;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.example.flightgear_planner_api.api.v1.exceptions.ApproachNotFoundException;
import com.example.flightgear_planner_api.api.v1.exceptions.IcaoCodeNotFoundException;
import com.example.flightgear_planner_api.api.v1.exceptions.LandingZoneNotFoundException;
import com.example.flightgear_planner_api.api.v1.exceptions.SidNotFoundException;
import com.example.flightgear_planner_api.api.v1.exceptions.StarNotFoundException;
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

    private static final Logger log = LoggerFactory.getLogger(AirportApi.class);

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
        List<PortDenominationDTO> denominations = dataManager.getPortMap()
                .entrySet()
                .stream()
                .map(entry -> new PortDenominationDTO(entry.getKey(), entry.getValue().getName()))
                .collect(Collectors.toList());

        if (sortBy != null)
            switch (sortBy) {
                case icao -> denominations.sort((p0, p1) -> p0.icao().compareTo(p1.icao()));
                case name -> denominations.sort((p0, p1) -> p0.name().compareTo(p1.name()));
            }

        if (sortBy == null)
            log.info("[PORT DENOMINATION LIST REQUEST]");
        else
            log.info("[PORT DENOMINATION LIST REQUEST] SortBy: {}", sortBy.toString());

        return ResponseEntity.ok(denominations);
    }

    @GetMapping("/search")
    public ResponseEntity<List<PortDenominationDTO>> searchPorts(@RequestParam String query) {
        return ResponseEntity.ok(dataManager.searchPort(query)
                .stream()
                .map(port -> new PortDenominationDTO(port.getIcao(), port.getName()))
                .toList());
    }

    @GetMapping("/{ICAO}")
    public ResponseEntity<Port> getAirportInfo(@PathVariable @IcaoCode String ICAO) {
        log.info("[PORT INFO REQUEST] ICAO: {}", ICAO);

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");

        return dataManager.getPort(ICAO).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/lnd-zones")
    public ResponseEntity<List<LandingZone>> getLandingZones(@PathVariable @IcaoCode String ICAO) {
        log.info("[PORT LANDING ZONE LIST REQUEST] ICAO: {}", ICAO);

        List<LandingZone> landingZones;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");

        landingZones = dataManager.getLandingZoneList(ICAO);

        return landingZones.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(landingZones);
    }

    @GetMapping("/{ICAO}/lnd-zones/{designation}")
    public ResponseEntity<LandingZone> getLandingZone(@PathVariable @IcaoCode String ICAO,
            @PathVariable @LndZone String designation) {
        log.info("[LANDING ZONE DETAIL REQUEST] ICAO: {}, designation: {}", ICAO, designation);

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        if (!dataManager.checkIfLandingZoneExists(ICAO, designation))
            throw new LandingZoneNotFoundException(
                    "The port '" + ICAO + "' doesn't contain a landing zone designated '" + designation + "'.");

        return dataManager.getLandingZone(ICAO, designation)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/lnd-zones/designations")
    public ResponseEntity<List<String>> getLandingZoneDesignations(@PathVariable @IcaoCode String ICAO) {
        log.info("[PORT LANDING ZONE DESIGNATION LIST REQUEST] ICAO: {}", ICAO);

        List<String> idList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");

        idList = dataManager.getLandingZoneIdByIcao(ICAO);

        return idList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(idList);
    }

    /***** ICAO areas section *****/

    @GetMapping(value = "/icao-macro-areas", params = "!code")
    public ResponseEntity<Map<String, String>> getMacroAreasMap() {
        return ResponseEntity.ok(dataManager.getIcaoMacroAreasMap());
    }

    @GetMapping(value = "/icao-country-prefixes", params = "!prefix")
    public ResponseEntity<Map<String, String>> getCountryPrefixesMap() {
        return ResponseEntity.ok(dataManager.getIcaoCountryPrefixesMap());
    }

    @GetMapping(value = "/icao-macro-areas", params = "code")
    public ResponseEntity<String> getMacroAreaByCode(@RequestParam String code) {
        return dataManager.getMacroAreaByCode(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping(value = "/icao-country-prefixes", params = "prefix")
    public ResponseEntity<String> getCountryByPrefix(@RequestParam String prefix) {
        return dataManager.getCountryByPrefixes(prefix)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /***** Procedure section *****/

    @GetMapping("/available-procedures")
    public ResponseEntity<List<String>> getAvailableProcedures() {
        log.info("[AVAILABLE PROCEDURE LIST REQUEST]");
        return ResponseEntity.ok(dataManager.getProcedureMap().keySet().stream().map(String::new).sorted().toList());
    }

    @GetMapping("/{ICAO}/procedures")
    public ResponseEntity<Procedure> getProceduresByIcao(@PathVariable @IcaoCode String ICAO) {
        log.info("[PROCEDURE REQUEST] ICAO: {}", ICAO);

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");

        return dataManager.getProcedure(ICAO).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /***** Sid section *****/

    @GetMapping("/{ICAO}/procedures/sid/names")
    public ResponseEntity<List<String>> getSidDenominationList(@PathVariable @IcaoCode String ICAO,
            @RequestParam @LndZone String rnw) {
        log.info("[SID NAME LIST REQUEST] ICAO: {}, rnw: {}", ICAO, rnw);

        List<String> sidList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        if (!dataManager.getLandingZoneIdByIcao(ICAO).contains(rnw))
            throw new LandingZoneNotFoundException(
                    "The port '" + ICAO + "' doesn't contain a landing zone designated '" + rnw + "'.");

        sidList = dataManager.getSidList(ICAO).stream()
                .filter(sid -> sid.getRunways().contains(rnw) || sid.getRunways().contains("All")
                        || sid.getRunways().isEmpty())
                .map(sid -> sid.getName()).toList();

        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    @GetMapping("/{ICAO}/procedures/sid/{sid}/trans-names")
    public ResponseEntity<List<String>> getSidTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String sid) {
        log.info("[SID TRANSITIONS NAME LIST REQUEST] ICAO: {}, SID: {}", ICAO, sid);

        Optional<Sid> sidResult;
        List<String> sidTrList = null;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        sidResult = dataManager.getSid(ICAO, sid);
        if (sidResult.isEmpty())
            throw new SidNotFoundException("The port '" + ICAO + "' doesn't have a sid named '" + sid + '.');
        sidTrList = sidResult.get().getSidTransitionList().stream().map(sidTr -> sidTr.getName()).toList();

        return sidTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidTrList);
    }

    @GetMapping("/{ICAO}/procedures/sid/{sid}")
    public ResponseEntity<Sid> getSid(@PathVariable @IcaoCode String ICAO, @PathVariable String sid) {
        log.info("[SID REQUEST] ICAO: {}, SID: {}", ICAO, sid);

        Optional<Sid> sidResult;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        sidResult = dataManager.getSid(ICAO, sid);
        if (sidResult.isEmpty())
            throw new SidNotFoundException("The port '" + ICAO + "' doesn't have a sid named '" + sid + '.');

        return ResponseEntity.ok(sidResult.get());
    }

    @GetMapping("/{ICAO}/procedures/sid")
    public ResponseEntity<List<Sid>> getSidList(@PathVariable @IcaoCode String ICAO) {
        log.info("[SID LIST REQUEST] ICAO: {}", ICAO);

        List<Sid> sidList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        sidList = dataManager.getSidList(ICAO);

        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    /***** Star section *****/

    @GetMapping("/{ICAO}/procedures/star/names")
    public ResponseEntity<List<String>> getStarDenominationList(@PathVariable @IcaoCode String ICAO,
            @RequestParam @LndZone String rnw) {
        log.info("[STAR NAME LIST REQUEST] ICAO: {}, rnw: {}", ICAO, rnw);

        List<String> starList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        if (!dataManager.getLandingZoneIdByIcao(ICAO).contains(rnw))
            throw new LandingZoneNotFoundException(
                    "The port '" + ICAO + "' doesn't contain a landing zone designated '" + rnw + "'.");

        starList = dataManager.getStarList(ICAO).stream()
                .filter(star -> star.getRunways().contains(rnw) || star.getRunways().contains("All")
                        || star.getRunways().isEmpty())
                .map(star -> star.getName()).toList();

        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    @GetMapping("/{ICAO}/procedures/star/{star}/trans-names")
    public ResponseEntity<List<String>> getStarTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String star) {
        log.info("[STAR TRANSITIONS NAME LIST REQUEST] ICAO: {}, STAR: {}", ICAO, star);

        Optional<Star> starResult;
        List<String> starTrList = null;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        starResult = dataManager.getStar(ICAO, star);
        if (starResult.isEmpty())
            throw new StarNotFoundException("The port '" + ICAO + "' doesn't have a star named '" + star + '.');
        starTrList = starResult.get().getStarTransitionList().stream().map(starTr -> starTr.getName()).toList();

        return starTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starTrList);
    }

    @GetMapping("/{ICAO}/procedures/star/{star}")
    public ResponseEntity<Star> getStar(@PathVariable @IcaoCode String ICAO, @PathVariable String star) {
        log.info("[STAR REQUEST] ICAO: {}, SID: {}, STAR: {}", ICAO, star);

        Optional<Star> starResult;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        starResult = dataManager.getStar(ICAO, star);
        if (starResult.isEmpty())
            throw new StarNotFoundException("The port '" + ICAO + "' doesn't have a star named '" + star + '.');

        return ResponseEntity.ok(starResult.get());
    }

    @GetMapping("/{ICAO}/procedures/star")
    public ResponseEntity<List<Star>> getStarList(@PathVariable @IcaoCode String ICAO) {
        log.info("[STAR LIST REQUEST] ICAO: {}", ICAO);

        List<Star> starList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        starList = dataManager.getStarList(ICAO);

        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    /***** Approach section *****/

    @GetMapping("/{ICAO}/procedures/approach/names")
    public ResponseEntity<List<String>> getApproachDenominationList(@PathVariable @IcaoCode String ICAO) {
        log.info("[APPROACH NAME LIST REQUEST] ICAO: {}", ICAO);

        List<String> appList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        appList = dataManager.getApproachList(ICAO).stream().map(app -> app.getName()).toList();

        return appList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appList);
    }

    @GetMapping("/{ICAO}/procedures/approach/{approach}/trans-names")
    public ResponseEntity<List<String>> getApproachTransitionDenominationList(@PathVariable @IcaoCode String ICAO,
            @PathVariable String approach) {
        log.info("[APPROACH TRANSITIONS NAME LIST REQUEST] ICAO: {}, Approach: {}", ICAO, approach);

        Optional<Approach> approachResult;
        List<String> appTrList = null;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        approachResult = dataManager.getApproach(ICAO, approach);
        if (approachResult.isEmpty())
            throw new ApproachNotFoundException(
                    "The port '" + ICAO + "' doesn't have an approach named '" + approach + '.');
        appTrList = approachResult.get().getApproachTransitionList().stream().map(appTr -> appTr.getName()).toList();

        return appTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appTrList);
    }

    @GetMapping("/{ICAO}/procedures/approach/{approach}")
    public ResponseEntity<Approach> getApproach(@PathVariable @IcaoCode String ICAO, @PathVariable String approach) {
        log.info("[APPROACH REQUEST] ICAO: {}, Approach: {}", ICAO, approach);

        Optional<Approach> approachResult;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        approachResult = dataManager.getApproach(ICAO, approach);
        if (approachResult.isEmpty())
            throw new ApproachNotFoundException(
                    "The port '" + ICAO + "' doesn't have an approach named '" + approach + '.');

        return ResponseEntity.ok(approachResult.get());
    }

    @GetMapping("/{ICAO}/procedures/approach")
    public ResponseEntity<List<Approach>> getApproachList(@PathVariable @IcaoCode String ICAO) {
        log.info("[APPROACH LIST REQUEST] ICAO: {}", ICAO);

        List<Approach> approachList;

        if (!dataManager.checkIfIcaoExists(ICAO))
            throw new IcaoCodeNotFoundException("The ICAO code '" + ICAO + "' was not found.");
        approachList = dataManager.getApproachList(ICAO);

        return approachList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(approachList);
    }

}
