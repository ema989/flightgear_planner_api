package com.example.flightgear_planner_api.air_data.interfaces;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Procedure;

public interface DataLoader {
    CompletableFuture<Map<String, Port>> loadPortMap();

    CompletableFuture<List<NavAid>> loadNavAidList();

    CompletableFuture<List<Fix>> loadFixList();

    CompletableFuture<List<AirwaySegment>> loadAirwaySegmentList();

    CompletableFuture<Map<String, Procedure>> loadProcedureMap();

    CompletableFuture<Map<String, String>> loadIcaoMacroAreasData();

    CompletableFuture<Map<String, String>> loadIcaoCountryPrefixesData();
}
