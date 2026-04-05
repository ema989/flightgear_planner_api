package com.example.flightgear_planner_api.api;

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
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class Airport {

    private final AirDataManager dataManager;

    public Airport(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/ports/existence")
    public ResponseEntity<Void> checkExists(@RequestParam String ICAO) {
        boolean found = dataManager.checkIfIcaoExists(ICAO);
        if (found)
            return ResponseEntity.ok(null);
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/ports")
    public ResponseEntity<Port> getAirportInfo(@RequestParam String ICAO) {
        Optional<Port> result = dataManager.getPort(ICAO.toUpperCase());

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

    @GetMapping("/ports/{ICAO}/lndzone")
    public ResponseEntity<List<String>> getMethodName(@PathVariable String ICAO) {
        List<String> idList = dataManager.getLandingZoneIdByIcao(ICAO.toUpperCase());

        if (idList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(idList);
    }

    @GetMapping("/ports/{ICAO}/procedures/sid/names")
    public ResponseEntity<List<String>> getSidDenominationList(@PathVariable String ICAO, @RequestParam String rnw) {
        List<String> sidList = dataManager.getSidList(ICAO).stream()
                .filter(sid -> sid.getRunways().contains(rnw) || sid.getRunways().contains("All")
                        || sid.getRunways().isEmpty())
                .map(sid -> sid.getName()).toList();

        if (sidList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(sidList);
    }

    @GetMapping("/ports/{ICAO}/procedures/sid/transNames")
    public ResponseEntity<List<String>> getSidTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String sid) {
        Optional<Sid> result = dataManager.getSid(ICAO.toUpperCase(), sid);
        List<String> sidTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        sidTrList = result.get().getSidTransitionList().stream().map(sidTr -> sidTr.getName()).toList();

        if (sidTrList.isEmpty())
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok(sidTrList);
    }

    @GetMapping("/ports/{ICAO}/procedures/star/names")
    public ResponseEntity<List<String>> getStarDenominationList(@PathVariable String ICAO, @RequestParam String rnw) {
        List<String> starList = dataManager.getStarList(ICAO).stream()
                .filter(star -> star.getRunways().contains(rnw) || star.getRunways().contains("All")
                        || star.getRunways().isEmpty())
                .map(star -> star.getName()).toList();

        if (starList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(starList);
    }

    @GetMapping("/ports/{ICAO}/procedures/star/transNames")
    public ResponseEntity<List<String>> getStarTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String star) {
        Optional<Star> result = dataManager.getStar(ICAO.toUpperCase(), star);
        List<String> starTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        starTrList = result.get().getStarTransitionList().stream().map(starTr -> starTr.getName()).toList();

        if (starTrList.isEmpty())
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok(starTrList);
    }

    @GetMapping("/ports/{ICAO}/procedures/approach/names")
    public ResponseEntity<List<String>> getApproachDenominationList(@PathVariable String ICAO) {
        List<String> appList = dataManager.getApproachList(ICAO).stream().map(app -> app.getName()).toList();

        if (appList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(appList);
    }

    @GetMapping("/ports/{ICAO}/procedures/approach/transNames")
    public ResponseEntity<List<String>> getApproachTransitionDenominationList(@PathVariable String ICAO,
            @RequestParam String approach) {
        Optional<Approach> result = dataManager.getApproach(ICAO.toUpperCase(), approach);
        List<String> appTrList = null;

        if (result.isEmpty())
            return ResponseEntity.notFound().build();

        appTrList = result.get().getApproachTransitionList().stream().map(appTr -> appTr.getName()).toList();

        if (appTrList.isEmpty())
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok(appTrList);
    }

    /*******************************/

    @GetMapping("/ports/procedures")
    public ResponseEntity<Procedure> getProcedure(@RequestParam String ICAO) {
        Optional<Procedure> result = dataManager.getProcedure(ICAO.toUpperCase());

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

    @GetMapping(value = "/ports/procedures/{icao}/sid", params = "!id")
    public ResponseEntity<List<Sid>> getSidList(@PathVariable String icao) {
        List<Sid> sidList = dataManager.getSidList(icao.toUpperCase());

        if (sidList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(sidList);
    }

    @GetMapping(value = "/ports/procedures/{icao}/sid", params = "id")
    public ResponseEntity<Sid> getSid(@PathVariable String icao, @RequestParam String id) {
        Optional<Sid> result = dataManager.getSid(icao.toUpperCase(), id);

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

    @GetMapping(value = "/ports/procedures/{icao}/star", params = "!id")
    public ResponseEntity<List<Star>> getStarList(@PathVariable String icao) {
        List<Star> starList = dataManager.getStarList(icao.toUpperCase());

        if (starList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(starList);
    }

    @GetMapping(value = "/ports/procedures/{icao}/star", params = "id")
    public ResponseEntity<Star> getStar(@PathVariable String icao, @RequestParam String id) {
        Optional<Star> result = dataManager.getStar(icao.toUpperCase(), id);

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

    @GetMapping(value = "/ports/procedures/{icao}/approach", params = "!id")
    public ResponseEntity<List<Approach>> getApproachList(@PathVariable String icao) {
        List<Approach> sidList = dataManager.getApproachList(icao.toUpperCase());

        if (sidList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(sidList);
    }

    @GetMapping(value = "/ports/procedures/{icao}/approach", params = "id")
    public ResponseEntity<Approach> getApproach(@PathVariable String icao, @RequestParam String id) {
        Optional<Approach> result = dataManager.getApproach(icao.toUpperCase(), id);

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

}
