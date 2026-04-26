package com.example.flightgear_planner_api.api;

import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;

@RestController
public class Airplane {

    private static final Logger log = LoggerFactory.getLogger(Airplane.class);

    private final AirDataManager dataManager;

    public Airplane(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/planes")
    public ResponseEntity<List<String>> getPlaneModelList() {
        return ResponseEntity.ok(dataManager.getPlaneModelList());
    }

}
