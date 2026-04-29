package com.example.flightgear_planner_api.api.v1;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.dto.PortDenominationDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/ports")
public class AirportApi {

    private final AirDataManager dataManager;

    public AirportApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping
    public ResponseEntity<List<PortDenominationDTO>> getPortDenominations() {
        List<PortDenominationDTO> denominations = dataManager.getPortMap().entrySet().stream()
                .map(entry -> new PortDenominationDTO(entry.getKey(), entry.getValue().getName()))
                .toList();

        return denominations.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(denominations);
    }

    @GetMapping("/{ICAO}")
    public ResponseEntity<Port> getAirportInfo(@PathVariable String ICAO) {
        return dataManager.getPort(ICAO.toUpperCase()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/lnd-zones")
    public ResponseEntity<List<String>> getLandingZones(@PathVariable String ICAO) {
        List<String> idList = dataManager.getLandingZoneIdByIcao(ICAO.toUpperCase());

        return idList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(idList);
    }

    @GetMapping("/{ICAO}/procedures/sid/names")
    public ResponseEntity<List<String>> getSidDenominationList(@PathVariable String ICAO, @RequestParam String rnw) {
        List<String> sidList = dataManager.getSidList(ICAO).stream()
                .filter(sid -> sid.getRunways().contains(rnw) || sid.getRunways().contains("All")
                        || sid.getRunways().isEmpty())
                .map(sid -> sid.getName()).toList();

        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    @GetMapping("/{ICAO}/procedures/sid/trans-names")
    public ResponseEntity<List<String>> getSidTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String sid) {
        Optional<Sid> result = dataManager.getSid(ICAO.toUpperCase(), sid);
        List<String> sidTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        sidTrList = result.get().getSidTransitionList().stream().map(sidTr -> sidTr.getName()).toList();

        return sidTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidTrList);
    }

    @GetMapping("/{ICAO}/procedures/star/names")
    public ResponseEntity<List<String>> getStarDenominationList(@PathVariable String ICAO, @RequestParam String rnw) {
        List<String> starList = dataManager.getStarList(ICAO).stream()
                .filter(star -> star.getRunways().contains(rnw) || star.getRunways().contains("All")
                        || star.getRunways().isEmpty())
                .map(star -> star.getName()).toList();

        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    @GetMapping("/{ICAO}/procedures/star/trans-names")
    public ResponseEntity<List<String>> getStarTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String star) {
        Optional<Star> result = dataManager.getStar(ICAO.toUpperCase(), star);
        List<String> starTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        starTrList = result.get().getStarTransitionList().stream().map(starTr -> starTr.getName()).toList();

        return starTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starTrList);
    }

    @GetMapping("/{ICAO}/procedures/approach/names")
    public ResponseEntity<List<String>> getApproachDenominationList(@PathVariable String ICAO) {
        List<String> appList = dataManager.getApproachList(ICAO).stream().map(app -> app.getName()).toList();

        return appList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appList);
    }

    @GetMapping("/{ICAO}/procedures/approach/trans-names")
    public ResponseEntity<List<String>> getApproachTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String approach) {
        Optional<Approach> result = dataManager.getApproach(ICAO.toUpperCase(), approach);
        List<String> appTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        appTrList = result.get().getApproachTransitionList().stream().map(appTr -> appTr.getName()).toList();

        return appTrList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(appTrList);
    }

    /*******************************/

    @GetMapping("/available-procedures")
    public ResponseEntity<List<String>> getAvailableProcedures() {
        return ResponseEntity.ok(dataManager.getProcedureMap().keySet().stream().map(String::new).sorted().toList());
    }

    @GetMapping("/{ICAO}/procedures")
    public ResponseEntity<Procedure> getProceduresByIcao(@PathVariable String ICAO) {
        return dataManager.getProcedure(ICAO.toUpperCase()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/sid/{sid}")
    public ResponseEntity<Sid> getSid(@PathVariable String ICAO, @PathVariable String sid) {
        return dataManager.getSid(ICAO.toUpperCase(), sid).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/star/{star}")
    public ResponseEntity<Star> getStar(@PathVariable String ICAO, @PathVariable String star) {
        return dataManager.getStar(ICAO.toUpperCase(), star).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/approach/{approach}")
    public ResponseEntity<Approach> getApproach(@PathVariable String ICAO, @PathVariable String approach) {
        return dataManager.getApproach(ICAO.toUpperCase(), approach).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{ICAO}/procedures/sid")
    public ResponseEntity<List<Sid>> getSidList(@PathVariable String ICAO) {
        List<Sid> sidList = dataManager.getSidList(ICAO.toUpperCase());
        return sidList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(sidList);
    }

    @GetMapping("/{ICAO}/procedures/star")
    public ResponseEntity<List<Star>> getStarList(@PathVariable String ICAO) {
        List<Star> starList = dataManager.getStarList(ICAO.toUpperCase());
        return starList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(starList);
    }

    @GetMapping("/{ICAO}/procedures/approach")
    public ResponseEntity<List<Approach>> getApproachList(@PathVariable String ICAO) {
        List<Approach> approachList = dataManager.getApproachList(ICAO.toUpperCase());
        return approachList.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(approachList);
    }

}
