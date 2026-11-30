package com.example.flightgear_planner_api.api.v1;

import java.util.List;
import java.util.Objects;
import java.util.ArrayList;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Intersection;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.api.v1.custom_validators.Latitude;
import com.example.flightgear_planner_api.api.v1.custom_validators.Longitude;
import com.example.flightgear_planner_api.api.v1.custom_validators.Range;
import com.example.flightgear_planner_api.dto.SimplePortDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/points")
public class MapPointApi {

    private static final Logger log = LoggerFactory.getLogger(MapPointApi.class);

    private final AirDataManager dataManager;

    public MapPointApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping(params = "id")
    public ResponseEntity<List<? extends MapPoint>> getPoints(@RequestParam String id) {
        log.info("[MAP POINT LIST SEARCH REQUEST] id: {}", id);
        List<? extends MapPoint> resultList = dataManager.getPoints(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends MapPoint>> getPoints(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon, @RequestParam @Range int range) {
        log.info("[MAP POINT LIST SEARCH REQUEST] lat: {}, lon: {}, range: {}", lat, lon, range);
        List<? extends MapPoint> resultList = dataManager.getPoints(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(params = "query")
    public ResponseEntity<List<? extends Object>> search(@RequestParam String query) {
        log.info("[GENERIC SEARCH REQUEST] query: {}", query);

        List<Object> resultList = new ArrayList<>(dataManager.search(query));

        if (!resultList.isEmpty()) {
            for (int i = 0; i < resultList.size(); i++) {
                MapPoint currPoint = (MapPoint) resultList.get(i);
                Port currPort;
                if (!currPoint.getMapPointType().equals(MapPointType.PORT))
                    continue;
                currPort = (Port) currPoint;
                resultList.set(i, SimplePortDTO.convertToDTO(currPort));
            }
        }

        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/navaids", params = "id")
    public ResponseEntity<List<? extends NavAid>> getNavAids(@RequestParam String id) {
        log.info("[NAV AID LIST SEARCH REQUEST] id: {}", id);
        List<? extends NavAid> resultList = dataManager.getNavAids(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/navaids", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends NavAid>> getNavAids(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon, @RequestParam @Range int range) {
        log.info("[NAV AID LIST SEARCH REQUEST] lat: {}, lon: {}, range: {}", lat, lon, range);
        List<? extends NavAid> resultList = dataManager.getNavAids(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/fixes", params = "id")
    public ResponseEntity<List<? extends Fix>> getFixes(@RequestParam String id) {
        log.info("[FIX LIST SEARCH REQUEST] id: {}", id);
        List<? extends Fix> resultList = dataManager.getFix(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/fixes", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends Fix>> getFixes(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon, @RequestParam @Range int range) {
        log.info("[FIX LIST SEARCH REQUEST] lat: {}, lon: {}, range: {}", lat, lon, range);
        List<? extends Fix> resultList = dataManager.getFix(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/intersections", params = "id")
    public ResponseEntity<List<? extends Intersection>> getIntersections(@RequestParam String id) {
        log.info("[INTERSECTION LIST SEARCH REQUEST] id: {}", id);
        List<? extends Intersection> resultList = dataManager.getIntersection(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/intersections", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends Intersection>> getIntersections(@RequestParam @Latitude double lat,
            @RequestParam @Longitude double lon, @RequestParam @Range int range) {
        log.info("[INTERSECTION LIST SEARCH REQUEST] lat: {}, lon: {}, range: {}", lat, lon, range);
        List<? extends Intersection> resultList = dataManager.getIntersection(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/segment", params = "id")
    public ResponseEntity<List<? extends AirwaySegment>> getSegmentsById(@RequestParam String id) {
        log.info("[AIRWAY LIST SEARCH REQUEST] id: {}", id);
        List<? extends AirwaySegment> resultList = dataManager.getSegmentListById(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

}
