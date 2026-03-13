package com.example.flightgear_planner_api.air_data.entities;

public class Coordinates {

    private static final double DELTA = 0.003; // 0.0003 0.025 0.003
    private double latitude;
    private double longitude;

    public Coordinates(double latitude, double longitude) {
        if (latitude < -180d || latitude > 180d)
            throw new IllegalArgumentException("latitude isn't valid");
        if (longitude < -180d || longitude > 180d)
            throw new IllegalArgumentException("longitude isn't valid");

        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double[] getCoordinates() {
        return new double[] { latitude, longitude };
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof Coordinates))
            return false;

        Coordinates other = (Coordinates) obj;
        return Math.abs(latitude - other.latitude) < DELTA && Math.abs(longitude - other.longitude) < DELTA;
    }

    @Override
    public String toString() {
        return "[" + latitude + "," + longitude + "]";
    }

    @Override
    public int hashCode() {
        // long latBucket = Math.round(latitude / DELTA);
        // long lonBucket = Math.round(longitude / DELTA);
        // return Objects.hash(latBucket, lonBucket);

        return 0; // Leave to 0
    }

}
