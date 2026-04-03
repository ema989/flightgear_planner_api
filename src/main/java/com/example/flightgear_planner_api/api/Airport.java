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

    @GetMapping("/ports")
    public ResponseEntity<Port> getAirportInfo(@RequestParam String ICAO) {
        Optional<Port> result = dataManager.getPort(ICAO.toUpperCase());

        if (result.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result.get());
    }

    @GetMapping("/ports/{icao}/lndzone")
    public ResponseEntity<List<String>> getMethodName(@PathVariable String icao) {
        List<String> idList = dataManager.getLandingZoneIdByIcao(icao.toUpperCase());

        if (idList.isEmpty())
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok(idList);
    }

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
