package com.example.flightgear_planner_api.api.v1;

import java.util.Base64;
import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1")
public class AirplaneApi {

    private static final Logger log = LoggerFactory.getLogger(AirplaneApi.class);

    private final AirDataManager dataManager;

    public AirplaneApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping(value = "/planes", params = "!model")
    public ResponseEntity<List<String>> getPlaneModelList() {
        log.info("[PLANE LIST REQUEST]");
        return ResponseEntity.ok(dataManager.getPlaneModelList());
    }

    @GetMapping(value = "/planes", params = "model")
    public ResponseEntity<Plane> getPlane(@RequestParam String model) {
        log.info("[PATH SEARCH REQUEST] Model: {}", model);
        return dataManager.getPlane(new String(Base64.getUrlDecoder().decode(model)))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
