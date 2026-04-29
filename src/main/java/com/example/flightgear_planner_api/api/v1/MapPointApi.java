package com.example.flightgear_planner_api.api.v1;

import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Intersection;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.utilities.AirDataManager;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/points")
public class MapPointApi {

    private final AirDataManager dataManager;

    public MapPointApi(AirDataManager dataManager) {
        this.dataManager = Objects.requireNonNull(dataManager, "dataManager can't be null");
    }

    @GetMapping(params = "id")
    public ResponseEntity<List<? extends MapPoint>> getPoints(@RequestParam String id) {
        List<? extends MapPoint> resultList = dataManager.getPoints(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends MapPoint>> getPoints(@RequestParam double lat, @RequestParam double lon,
            @RequestParam int range) {
        List<? extends MapPoint> resultList = dataManager.getPoints(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/navaids", params = "id")
    public ResponseEntity<List<? extends NavAid>> getNavAids(@RequestParam String id) {
        List<? extends NavAid> resultList = dataManager.getNavAids(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/navaids", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends NavAid>> getNavAids(@RequestParam double lat, @RequestParam double lon,
            @RequestParam int range) {
        List<? extends NavAid> resultList = dataManager.getNavAids(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/fixes", params = "id")
    public ResponseEntity<List<? extends Fix>> getFixes(@RequestParam String id) {
        List<? extends Fix> resultList = dataManager.getFix(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/fixes", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends Fix>> getFixes(@RequestParam double lat, @RequestParam double lon,
            @RequestParam int range) {
        List<? extends Fix> resultList = dataManager.getFix(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/intersections", params = "id")
    public ResponseEntity<List<? extends Intersection>> getIntersections(@RequestParam String id) {
        List<? extends Intersection> resultList = dataManager.getIntersection(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/intersections", params = { "lat", "lon", "range" })
    public ResponseEntity<List<? extends Intersection>> getIntersections(@RequestParam double lat,
            @RequestParam double lon,
            @RequestParam int range) {
        List<? extends Intersection> resultList = dataManager.getIntersection(new Coordinates(lat, lon), range);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

    @GetMapping(value = "/segment", params = "id")
    public ResponseEntity<List<? extends AirwaySegment>> getSegmentsById(@RequestParam String id) {
        List<? extends AirwaySegment> resultList = dataManager.getSegmentListById(id);
        return resultList.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(resultList);
    }

}
