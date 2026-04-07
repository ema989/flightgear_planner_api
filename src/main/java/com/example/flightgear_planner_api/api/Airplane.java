package com.example.flightgear_planner_api.api;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.FlightUtilities;
import com.example.flightgear_planner_api.utilities.FlightUtilities.FuelData;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class Airplane {

    private final AirDataManager dataManager;

    public Airplane(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/plane")
    public ResponseEntity<List<String>> getPlaneModelList() {
        return ResponseEntity.ok(dataManager.getPlaneModelList());
    }

    @GetMapping("/plane/fuel")
    public ResponseEntity<FuelData> getFuelPlan(@RequestParam String model, @RequestParam double clbTime,
            @RequestParam double crTime, @RequestParam double dscTime) {
        Optional<Plane> plane = dataManager.getPlane(model);

        if (plane.isEmpty())
            return ResponseEntity.badRequest().build();

        return ResponseEntity.ok(
                FlightUtilities.calculateFuelAmmount((double) plane.get().getFuelFlow_lbs(), clbTime, crTime, dscTime));
    }

}
