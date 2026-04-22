package com.example.flightgear_planner_api.dto;

import java.util.List;

public record FlightplanDTO(
		String from,
		String to,

		Double length,
		Double estTime,

		List<WaypointDTO> waypoints,
		String xmlBase64Flightplan) {
}
