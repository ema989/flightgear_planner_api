package com.example.flightgear_planner_api.api.v1;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.dto.FuelCalcRequestDTO;
import com.example.flightgear_planner_api.dto.FuelDataDTO;
import com.example.flightgear_planner_api.network.metar.MetarRequest;
import com.example.flightgear_planner_api.network.metar.entities.MetarHttpResponse;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.FlightUtilities;
import com.example.flightgear_planner_api.utilities.FlightUtilities.FuelData;

import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/utils")
public class UtilsApi {

    private static final Logger log = LoggerFactory.getLogger(UtilsApi.class);

    private final AirDataManager dataManager;

    public UtilsApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping("/metar")
    public ResponseEntity<String> getMetarData(@RequestParam String ICAO) {
        MetarHttpResponse response = MetarRequest.getMetarData(ICAO);
        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

    @PostMapping(value = "/fuelcalc", consumes = { "application/json" })
    public ResponseEntity<FuelDataDTO> calculateFuel(@RequestBody FuelCalcRequestDTO request) {
        Optional<Plane> planeResult = dataManager.getPlane(request.model());
        int tasSpeed;
        double cruiseLen;
        int cruiseAltitude;
        int clbRatio;
        int dscRatio;
        Plane plane;
        FuelData fuelData;

        try {
            if (planeResult.isEmpty())
                return ResponseEntity.badRequest().build();

            plane = planeResult.get();

            cruiseLen = Double.parseDouble(request.cruiseLen());

            cruiseAltitude = FlightUtilities.parseAltitudeFt(request.altitude());

            clbRatio = request.clbRatio().isBlank() ? 0 : Integer.parseInt(request.clbRatio());
            dscRatio = request.dscRatio().isBlank() ? 0 : Integer.parseInt(request.dscRatio());

            if (request.speed().matches("^[0-9]{2,}$"))
                tasSpeed = FlightUtilities.parseTasSpeed(request.speed());
            else if (request.speed().matches("^[0-9].[0-9]+$"))
                tasSpeed = FlightUtilities.parseMachToTasSpeed(request.speed(), cruiseAltitude);
            else
                return ResponseEntity.badRequest().build();

            fuelData = FlightUtilities.calculateFuelAmount(cruiseLen, plane.getCruiseSpeed(), tasSpeed, cruiseAltitude,
                    clbRatio, dscRatio, plane.getFuelFlow_lbs());

            return ResponseEntity.ok(fuelData.toDTO());
        } catch (NumberFormatException e) {
            log.error(e.toString());
            return ResponseEntity.badRequest().build();
        }
    }

}
