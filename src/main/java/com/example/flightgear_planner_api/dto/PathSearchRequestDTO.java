package com.example.flightgear_planner_api.dto;

public record PathSearchRequestDTO(
        String icaoDep,
        String depLnz,
        String sid,
        String sidTr,
        String icaoArr,
        String arrLnz,
        String star,
        String starTr,
        String approach,
        String approachTr,
        String airwayType,
        String pathAlgorithm,
        String speed,
        String altitude,
        String climbRate,
        String descendRatio) {
}
