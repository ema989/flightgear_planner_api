package com.example.flightgear_planner_api.startup;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.example.flightgear_planner_api.air_data.dao.LocalDataLoader;
import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.airplane_data.dao.LocalPlaneLoader;
import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.airplane_data.interfaces.PlaneLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class DatabaseLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseLoader.class);

    @Override
    public void run(ApplicationArguments args) throws Exception {
        LocalDataLoader loader = new LocalDataLoader();
        PlaneLoader planeLoader = new LocalPlaneLoader();
        CompletableFuture<Map<String, Port>> portFuture = loader.loadPortMap();
        CompletableFuture<List<Fix>> fixFuture = loader.loadFixList();
        CompletableFuture<List<NavAid>> navaidFuture = loader.loadNavAidList();
        CompletableFuture<List<AirwaySegment>> airwayFuture = loader.loadAirwaySegmentList();
        CompletableFuture<Map<String, Procedure>> procedureFuture = loader.loadProcedureMap();
        CompletableFuture<List<Plane>> planeFuture = planeLoader.loadPlanes();

        log.info("Data loading started");

        CompletableFuture.allOf(portFuture, fixFuture, navaidFuture, airwayFuture, procedureFuture, planeFuture)
                .exceptionally(ex -> {
                    ex.printStackTrace();
                    Runtime.getRuntime().exit(-1);
                    return null;
                }).join();

        log.info("Data loading completed");
    }

}
