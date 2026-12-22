package com.example.flightgear_planner_api.utilities;

import java.util.ArrayList;
import java.util.List;

import com.example.flightgear_planner_api.air_data.entities.Coordinates;

public final class ProcedureGeometry {

    private static final double EARTH_RADIUS_NM = 3440.065;
    private static final double EPSILON = 1e-10;

    /*
     * Local Cartesian coordinates:
     * x = East (NM)
     * y = North (NM)
     */
    private static class Point2D {
        final double x;
        final double y;

        Point2D(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    /**
     * Intersection between a trajectory and a VOR radial.
     *
     * The trajectory starts at 'start' and follows 'course'.
     * The radial originates from the VOR station and follows 'radial'.
     */
    public static Coordinates calculateVorIntercept(
            Coordinates start,
            Coordinates vor,
            double course,
            double radial) {

        validateBearing(course);
        validateBearing(radial);

        // Local cartesian system with origin at start
        Point2D p = new Point2D(0, 0);
        Point2D s = toLocal(vor, start);

        Point2D v = direction(course);
        Point2D w = direction(radial);

        double denominator = cross(v, w);

        // Parallel track and radial
        if (Math.abs(denominator) < EPSILON)
            return null;

        Point2D q = new Point2D(s.x - p.x, s.y - p.y);

        double t = cross(q, w) / denominator;
        double u = cross(q, v) / denominator;

        // The intersection must be located ahead of the aircraft and on the positive
        // radial.
        if (t < -EPSILON || u < -EPSILON)
            return null;

        Point2D intersection = new Point2D(
                p.x + t * v.x,
                p.y + t * v.y);

        return fromLocal(intersection, start);
    }

    /**
     * Intersection between a trajectory and a DME circle.
     *
     * Returns the first intersection point that can be reached
     * by following the course.
     */
    public static Coordinates calculateDmeIntercept(
            Coordinates start,
            Coordinates dmeStation,
            double course,
            double dmeDistance) {

        validateBearing(course);
        validateDistance(dmeDistance);

        // Origin at the DME station location
        Point2D p = toLocal(start, dmeStation);
        Point2D v = direction(course);

        // Equation: |p + t*v|² = radius²
        double a = dot(v, v);
        double b = 2 * dot(p, v);
        double c = dot(p, p) - dmeDistance * dmeDistance;

        double discriminant = b * b - 4 * a * c;

        if (discriminant < -EPSILON)
            return null;

        discriminant = Math.max(0, discriminant);

        double sqrt = Math.sqrt(discriminant);

        double t1 = (-b - sqrt) / (2 * a);
        double t2 = (-b + sqrt) / (2 * a);

        double t = Double.POSITIVE_INFINITY;

        if (t1 >= -EPSILON)
            t = Math.max(0, t1);

        if (t2 >= -EPSILON)
            t = Math.min(t, Math.max(0, t2));

        if (!Double.isFinite(t))
            return null;

        Point2D intersection = new Point2D(
                p.x + t * v.x,
                p.y + t * v.y);

        return fromLocal(intersection, dmeStation);
    }

    /**
     * Generates the points for a DME arc.
     *
     * clockwise = true -> clockwise direction
     * clockwise = false -> counter-clockwise direction
     *
     * segments = number of segments in the arc.
     */
    public static List<Coordinates> calculateDmeArc(
            Coordinates dmeStation,
            Coordinates arcStart,
            Coordinates arcEnd,
            double dmeDistance,
            boolean clockwise,
            int segments) {

        validateDistance(dmeDistance);

        if (segments < 1)
            throw new IllegalArgumentException(
                    "segments must be greater than zero");

        Point2D start = toLocal(arcStart, dmeStation);
        Point2D end = toLocal(arcEnd, dmeStation);

        double startAngle = Math.atan2(start.x, start.y);
        double endAngle = Math.atan2(end.x, end.y);

        double delta = endAngle - startAngle;

        // Normalization of the angular difference
        if (clockwise) {
            while (delta < 0)
                delta += 2 * Math.PI;
        } else {
            while (delta > 0)
                delta -= 2 * Math.PI;
        }

        List<Coordinates> result = new ArrayList<>();

        for (int i = 0; i <= segments; i++) {

            double fraction = (double) i / segments;
            double angle = startAngle + delta * fraction;

            Point2D point = new Point2D(
                    dmeDistance * Math.sin(angle),
                    dmeDistance * Math.cos(angle));

            result.add(fromLocal(point, dmeStation));
        }

        return result;
    }

    // --------------------------------------------------
    // Geographic / Cartesian conversions
    // --------------------------------------------------

    private static Point2D toLocal(Coordinates point, Coordinates origin) {

        double lat0 = Math.toRadians(origin.getLatitude());
        double lat = Math.toRadians(point.getLatitude());

        double deltaLat = lat - lat0;
        double deltaLon = Math.toRadians(
                normalizeLongitude(
                        point.getLongitude() - origin.getLongitude()));

        double x = EARTH_RADIUS_NM * deltaLon * Math.cos(lat0);
        double y = EARTH_RADIUS_NM * deltaLat;

        return new Point2D(x, y);
    }

    private static Coordinates fromLocal(Point2D point, Coordinates origin) {

        double lat0 = Math.toRadians(origin.getLatitude());

        double latitude = origin.getLatitude()
                + Math.toDegrees(point.y / EARTH_RADIUS_NM);

        double longitude = origin.getLongitude()
                + Math.toDegrees(
                        point.x / (EARTH_RADIUS_NM * Math.cos(lat0)));

        longitude = normalizeLongitude(longitude);

        return new Coordinates(latitude, longitude);
    }

    // --------------------------------------------------
    // Geometric operations
    // --------------------------------------------------

    private static Point2D direction(double bearing) {

        double angle = Math.toRadians(bearing);

        return new Point2D(
                Math.sin(angle),
                Math.cos(angle));
    }

    private static double dot(Point2D a, Point2D b) {
        return a.x * b.x + a.y * b.y;
    }

    private static double cross(Point2D a, Point2D b) {
        return a.x * b.y - a.y * b.x;
    }

    // --------------------------------------------------
    // Validations and normalizations
    // --------------------------------------------------

    private static void validateBearing(double bearing) {
        if (!Double.isFinite(bearing)
                || bearing < 0
                || bearing > 360) {
            throw new IllegalArgumentException(
                    "Bearing must be between 0 and 360 degrees");
        }
    }

    private static void validateDistance(double distance) {
        if (!Double.isFinite(distance) || distance <= 0) {
            throw new IllegalArgumentException(
                    "Distance must be greater than zero");
        }
    }

    private static double normalizeLongitude(double longitude) {
        return ((longitude + 180) % 360 + 360) % 360 - 180;
    }

}
