package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

public class AirwaySegment {
    private String startId;
    private Coordinates startCoordinates;
    private String endId;
    private Coordinates endCoordinates;
    private AirwaySegmentType type;
    private int baseAltitude;
    private int topAltitude;
    private String segmentId;

    public AirwaySegment(String segmentId, String startId, Coordinates startCoordinates, String endId,
            Coordinates endCoordinates, AirwaySegmentType type, int baseAltitude, int topAltitude) {
        Objects.requireNonNull(segmentId, "segmentId can't be null");
        Objects.requireNonNull(startId, "startId can't be null");
        Objects.requireNonNull(startCoordinates, "startCoordinates can't be null");
        Objects.requireNonNull(endId, "endId can't be null");
        Objects.requireNonNull(endCoordinates, "endCoordinates can't be null");
        Objects.requireNonNull(type, "type can't be null");

        if (segmentId.isBlank())
            throw new IllegalArgumentException("segmentId can't be blank");
        if (startId.isBlank())
            throw new IllegalArgumentException("startId can't be blank");
        if (endId.isBlank())
            throw new IllegalArgumentException("endId can't be blank");

        this.segmentId = segmentId;
        this.startId = startId;
        this.startCoordinates = startCoordinates;
        this.endId = endId;
        this.endCoordinates = endCoordinates;
        this.type = type;
        this.baseAltitude = baseAltitude;
        this.topAltitude = topAltitude;
    }

    public String getStartId() {
        return startId;
    }

    public Coordinates getStartCoordinates() {
        return startCoordinates;
    }

    public String getEndId() {
        return endId;
    }

    public Coordinates getEndCoordinates() {
        return endCoordinates;
    }

    public AirwaySegmentType getType() {
        return type;
    }

    public int getBaseAltitude() {
        return baseAltitude;
    }

    public int getTopAltitude() {
        return topAltitude;
    }

    public String getSegmentId() {
        return segmentId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(startId, startCoordinates, endId, endCoordinates, type, baseAltitude, topAltitude,
                segmentId);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        AirwaySegment other = (AirwaySegment) o;
        return other.startId.equals(startId)
                && other.startCoordinates.equals(startCoordinates)
                && other.endId.equals(endId)
                && other.endCoordinates.equals(endCoordinates)
                && other.type.equals(type)
                && other.baseAltitude == baseAltitude
                && other.topAltitude == topAltitude
                && other.segmentId.equals(segmentId);
    }

    public enum AirwaySegmentType {
        HIGH, // > 18.000ft
        LOW // < 18.000ft
    }
}
