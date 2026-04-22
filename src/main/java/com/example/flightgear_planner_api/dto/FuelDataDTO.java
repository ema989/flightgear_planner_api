package com.example.flightgear_planner_api.dto;

public record FuelDataDTO(
        double taxi,
        double climb,
        double cruise,
        double descend,
        double contingency,
        double reserve,
        double total) {
}
