package com.example.flightgear_planner_api.configuration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.air_data.interfaces.DataLoader;
import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.airplane_data.interfaces.PlaneLoader;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.NavCalculator;

@Configuration
public class StartupDataConfiguration {

    private static final Logger log = LoggerFactory.getLogger(StartupDataConfiguration.class);

    @Bean
    public AirDataManager airDataManager(DataLoader loader, PlaneLoader planeLoader) throws Exception {
        log.info("Data loading started.");

        CompletableFuture<Map<String, Port>> portFuture = loader.loadPortMap();
        CompletableFuture<List<Fix>> fixFuture = loader.loadFixList();
        CompletableFuture<List<NavAid>> navaidFuture = loader.loadNavAidList();
        CompletableFuture<List<AirwaySegment>> airwayFuture = loader.loadAirwaySegmentList();
        CompletableFuture<Map<String, Procedure>> procedureFuture = loader.loadProcedureMap();
        CompletableFuture<Map<String, String>> icaoMacroAreasFuture = loader.loadIcaoMacroAreasData();
        CompletableFuture<Map<String, String>> icaoCountryPrefixesFuture = loader.loadIcaoCountryPrefixesData();
        CompletableFuture<List<Plane>> planeFuture = planeLoader.loadPlanes();

        CompletableFuture.allOf(portFuture, fixFuture, navaidFuture, airwayFuture, procedureFuture,
                icaoMacroAreasFuture, icaoCountryPrefixesFuture, planeFuture).join();
        log.info("Data loading completed.");

        log.info("AirDataManager initialize start.");
        AirDataManager manager = new AirDataManager();
        manager.initialize(
                portFuture.get(),
                navaidFuture.get(),
                fixFuture.get(),
                airwayFuture.get(),
                procedureFuture.get(),
                icaoMacroAreasFuture.get(),
                icaoCountryPrefixesFuture.get(),
                planeFuture.get()).join();

        log.info("AirDataManager initialized.");
        return manager;
    }

    @Bean
    public NavCalculator navCalculator(AirDataManager airDataManager) {
        log.info("Route calculator initialization started.");

        NavCalculator calculator = new NavCalculator();
        calculator.initialize(airDataManager).join();

        log.info("Route calculator initialization completed.");
        return calculator;
    }

}
