package com.example.flightgear_planner_api.api.v1;

import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.api.v1.custom_validators.Latitude;
import com.example.flightgear_planner_api.api.v1.custom_validators.Longitude;
import com.example.flightgear_planner_api.dto.FuelCalcRequestDTO;
import com.example.flightgear_planner_api.dto.FuelDataDTO;
import com.example.flightgear_planner_api.network.metar.MetarRequest;
import com.example.flightgear_planner_api.network.metar.entities.MetarHttpResponse;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.FlightUtilities;
import com.example.flightgear_planner_api.utilities.TSAGeoMag;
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
    private final TSAGeoMag geoMag;

    public UtilsApi(AirDataManager dataManager, TSAGeoMag geoMag) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
        this.geoMag = Objects.requireNonNull(geoMag, "geoMag can't be null");
    }

    @GetMapping("/metar")
    public ResponseEntity<String> getMetarData(@RequestParam String ICAO) {
        log.info("[METAR DATA REQUEST] ICAO: {}", ICAO);
        MetarHttpResponse response = MetarRequest.getMetarData(ICAO);
        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

    @PostMapping(value = "/fuelcalc", consumes = { "application/json" })
    public ResponseEntity<FuelDataDTO> calculateFuel(@RequestBody FuelCalcRequestDTO request) {
        log.info("[FUEL CALCULATION REQUEST]\n{}", request.toString());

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

    @GetMapping(value = "/geomag/declination", params = { "lat", "lon" })
    public ResponseEntity<Double> getDeclination(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon) {
        log.info("[DECLINATION CALCULATION REQUEST] lat: {}, lon: {}", lat, lon);
        return ResponseEntity.ok(geoMag.getDeclination(lat, lon));
    }

    @GetMapping(value = "/geomag/declination", params = { "lat", "lon", "year", "altitude" })
    public ResponseEntity<Double> getDeclination(@RequestParam double lat, @RequestParam double lon,
            @RequestParam double year, @RequestParam double altitude) {
        log.info("[DECLINATION CALCULATION REQUEST] lat: {}, lon: {}, year: {}, altitude: {}", lat, lon, year,
                altitude);
        return ResponseEntity.ok(geoMag.getDeclination(lat, lon, year, altitude));
    }

    @GetMapping(value = "/geomag/intensity", params = { "lat", "lon" })
    public ResponseEntity<Double> getIntensity(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon) {
        log.info("[INTENSITY CALCULATION REQUEST] lat: {}, lon: {}", lat, lon);
        return ResponseEntity.ok(geoMag.getIntensity(lat, lon));
    }

    @GetMapping(value = "/geomag/intensity", params = { "lat", "lon", "year", "altitude" })
    public ResponseEntity<Double> getIntensity(@RequestParam @Latitude double lat, @RequestParam @Longitude double lon,
            @RequestParam double year, @RequestParam double altitude) {
        log.info("[INTENSITY CALCULATION REQUEST] lat: {}, lon: {}, year: {}, altitude: {}", lat, lon, year, altitude);
        return ResponseEntity.ok(geoMag.getIntensity(lat, lon, year, altitude));
    }

    @GetMapping(value = "/geomag/intensity", params = { "type", "lat", "lon" })
    public ResponseEntity<Double> getIntensity(@RequestParam String type, @RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon) {
        log.info("[INTENSITY CALCULATION REQUEST] type: {}, lat: {}, lon: {}", type, lat, lon);
        return switch (type.toLowerCase()) {
            case "horizontal" -> ResponseEntity.ok(geoMag.getHorizontalIntensity(lat, lon));
            case "vertical" -> ResponseEntity.ok(geoMag.getVerticalIntensity(lat, lon));
            case "north" -> ResponseEntity.ok(geoMag.getNorthIntensity(lat, lon));
            case "east" -> ResponseEntity.ok(geoMag.getEastIntensity(lat, lon));
            default -> ResponseEntity.badRequest().build();
        };
    }

    @GetMapping(value = "/geomag/intensity", params = { "type", "lat", "lon", "year", "altitude" })
    public ResponseEntity<Double> getIntensity(@RequestParam String type, @RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon, @RequestParam double year, @RequestParam double altitude) {
        log.info("[INTENSITY CALCULATION REQUEST] type: {}, lat: {}, lon: {}, year: {}, altitude: {}", type, lat, lon,
                year, altitude);
        return switch (type.toLowerCase()) {
            case "horizontal" -> ResponseEntity.ok(geoMag.getHorizontalIntensity(lat, lon, year, altitude));
            case "vertical" -> ResponseEntity.ok(geoMag.getVerticalIntensity(lat, lon, year, altitude));
            case "north" -> ResponseEntity.ok(geoMag.getNorthIntensity(lat, lon, year, altitude));
            case "east" -> ResponseEntity.ok(geoMag.getEastIntensity(lat, lon));
            default -> ResponseEntity.badRequest().build();
        };
    }

    @GetMapping(value = "/geomag/dip-angle", params = { "lat", "lon" })
    public ResponseEntity<Double> getDipAngle(@RequestParam @Latitude double lat, @RequestParam @Longitude double lon) {
        log.info("[DIP ANGLE CALCULATION REQUEST] lat: {}, lon: {}", lat, lon);
        return ResponseEntity.ok(geoMag.getDipAngle(lat, lon));
    }

    @GetMapping(value = "/geomag/dip-angle", params = { "lat", "lon", "year", "altitude" })
    public ResponseEntity<Double> getDipAngle(@RequestParam @Latitude double lat, @RequestParam @Longitude double lon,
            @RequestParam double year, @RequestParam double altitude) {
        log.info("[DIP ANGLE CALCULATION REQUEST] lat: {}, lon: {}, year: {}, altitude: {}", lat, lon, year, altitude);
        return ResponseEntity.ok(geoMag.getDipAngle(lat, lon, year, altitude));
    }

}
