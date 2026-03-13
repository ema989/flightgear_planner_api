package com.example.flightgear_planner_api.airplane_data.interfaces;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;

public interface PlaneLoader {
    CompletableFuture<List<Plane>> loadPlanes();
}
