package com.example.flightgear_planner_api.api;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.network.metar.MetarRequest;
import com.example.flightgear_planner_api.network.metar.entities.MetarHttpResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class Utils {

    @GetMapping("/utils/metar")
    public ResponseEntity<String> getMetarData(@RequestParam String ICAO) {
        MetarHttpResponse response = MetarRequest.getMetarData(ICAO);
        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

}
