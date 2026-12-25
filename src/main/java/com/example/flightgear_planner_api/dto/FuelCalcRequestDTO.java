package com.example.flightgear_planner_api.dto;

public record FuelCalcRequestDTO(
        String model,
        String cruiseLen,
        String speed,
        String altitude,
        String clbRate,
        String dscRate) {
}
