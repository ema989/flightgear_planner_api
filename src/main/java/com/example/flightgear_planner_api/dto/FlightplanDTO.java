package com.example.flightgear_planner_api.dto;

import java.util.List;

public record FlightplanDTO(
		String from,
		String fromLndZone,
		String to,
		String toLndZone,
		String sid,
		String sidTransition,
		String star,
		String starTransition,
		String approach,
		String approachTransition,

		Integer cruiseAltitudeFt,
		Integer cruiseSpeedTas,
		Integer climbRatio,
		Integer descendRatio,

		Double length,
		Double estTime,

		List<WaypointDTO> waypoints,
		String xmlBase64Flightplan) {
}
