package com.example.flightgear_planner_api.network.telemetry;

import java.time.LocalTime;

public record PlaneTelemetry(
        LocalTime time,
        double latitude,
        double longitude,
        int altitude,
        int heading,
        int airSpeed_kt,
        float airSpeed_mach,
        float totalFuel) {

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();

        builder.append("Time: ").append(time.toString()).append("\n");
        builder.append("Coordinates: ").append(latitude).append(" - ").append(longitude).append("\n");
        builder.append("Altitude: ").append(altitude).append("\n");
        builder.append("Heading: ").append(heading).append("\n");
        builder.append("Speed: ").append(airSpeed_kt).append("(").append(airSpeed_mach).append(")\n");
        builder.append("Fuel: ").append(totalFuel);

        return builder.toString();
    }

    public static PlaneTelemetry parseFromXml(String xml) {
        String[] splitted = xml.split("\\s+");

        LocalTime time = LocalTime.parse(splitted[0]);
        double latitude = Double.parseDouble(splitted[1]);
        double longitude = Double.parseDouble(splitted[2]);
        int altitude = Integer.parseInt(splitted[3]);
        int heading = Integer.parseInt(splitted[4]);
        int airSpeed_kt = Integer.parseInt(splitted[5]);
        float airSpeed_mach = Float.parseFloat(splitted[6]);
        float totalFuel = Float.parseFloat(splitted[7]);

        return new PlaneTelemetry(time, latitude, longitude, altitude, heading, airSpeed_kt, airSpeed_mach, totalFuel);
    }

}
