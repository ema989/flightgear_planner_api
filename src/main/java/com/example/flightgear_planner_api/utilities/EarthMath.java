package com.example.flightgear_planner_api.utilities;

import java.util.ArrayList;
import java.util.List;

import com.example.flightgear_planner_api.air_data.entities.Coordinates;

public final class EarthMath {

    public static Coordinates calculateCentre(List<Coordinates> coordinateList) {
        double latitude = 0d;
        double longitude = 0d;

        for (Coordinates coord : coordinateList) {
            latitude += coord.getLatitude();
            longitude += coord.getLongitude();
        }
        latitude /= coordinateList.size();
        longitude /= coordinateList.size();

        return new Coordinates(latitude, longitude);
    }

    /**
     * Calculates geodetic distance between two points specified by
     * latitude/longitude using Vincenty inverse formula
     * for ellipsoids
     * 
     * @param lat1
     *             first point latitude in decimal degrees
     * @param lon1
     *             first point longitude in decimal degrees
     * @param lat2
     *             second point latitude in decimal degrees
     * @param lon2
     *             second point longitude in decimal degrees
     * @returns distance in meters between points with 5.10<sup>-4</sup> precision
     * @see <a href=
     *      "http://www.movable-type.co.uk/scripts/latlong-vincenty.html">Originally
     *      posted here</a>
     */
    private static double distVincenty(double lat1, double lon1, double lat2, double lon2) {
        double a = 6378137, b = 6356752.314245, f = 1 / 298.257223563; // WGS-84 ellipsoid params
        double L = Math.toRadians(lon2 - lon1);
        double U1 = Math.atan((1 - f) * Math.tan(Math.toRadians(lat1)));
        double U2 = Math.atan((1 - f) * Math.tan(Math.toRadians(lat2)));
        double sinU1 = Math.sin(U1), cosU1 = Math.cos(U1);
        double sinU2 = Math.sin(U2), cosU2 = Math.cos(U2);

        double sinLambda, cosLambda, sinSigma, cosSigma, sigma, sinAlpha, cosSqAlpha, cos2SigmaM;
        double lambda = L, lambdaP, iterLimit = 100;
        do {
            sinLambda = Math.sin(lambda);
            cosLambda = Math.cos(lambda);
            sinSigma = Math.sqrt((cosU2 * sinLambda) * (cosU2 * sinLambda)
                    + (cosU1 * sinU2 - sinU1 * cosU2 * cosLambda) * (cosU1 * sinU2 - sinU1 * cosU2 * cosLambda));
            if (sinSigma == 0)
                return 0; // co-incident points
            cosSigma = sinU1 * sinU2 + cosU1 * cosU2 * cosLambda;
            sigma = Math.atan2(sinSigma, cosSigma);
            sinAlpha = cosU1 * cosU2 * sinLambda / sinSigma;
            cosSqAlpha = 1 - sinAlpha * sinAlpha;
            cos2SigmaM = cosSigma - 2 * sinU1 * sinU2 / cosSqAlpha;
            if (Double.isNaN(cos2SigmaM))
                cos2SigmaM = 0; // equatorial line: cosSqAlpha=0 (§6)
            double C = f / 16 * cosSqAlpha * (4 + f * (4 - 3 * cosSqAlpha));
            lambdaP = lambda;
            lambda = L + (1 - C) * f * sinAlpha
                    * (sigma + C * sinSigma * (cos2SigmaM + C * cosSigma * (-1 + 2 * cos2SigmaM * cos2SigmaM)));
        } while (Math.abs(lambda - lambdaP) > 1e-12 && --iterLimit > 0);

        if (iterLimit == 0)
            return Double.NaN; // formula failed to converge

        double uSq = cosSqAlpha * (a * a - b * b) / (b * b);
        double A = 1 + uSq / 16384 * (4096 + uSq * (-768 + uSq * (320 - 175 * uSq)));
        double B = uSq / 1024 * (256 + uSq * (-128 + uSq * (74 - 47 * uSq)));
        double deltaSigma = B
                * sinSigma
                * (cos2SigmaM + B
                        / 4
                        * (cosSigma * (-1 + 2 * cos2SigmaM * cos2SigmaM) - B / 6 * cos2SigmaM
                                * (-3 + 4 * sinSigma * sinSigma) * (-3 + 4 * cos2SigmaM * cos2SigmaM)));
        double dist = b * A * (sigma - deltaSigma);

        return dist;
    }

    public static double distVincentyNm(Coordinates coordinates1, Coordinates coordinates2) {
        return (distVincenty(coordinates1.getLatitude(), coordinates1.getLongitude(), coordinates2.getLatitude(),
                coordinates2.getLongitude()) / 1000) * 0.539957;
    }

    private static double bearing(double lat1, double lon1, double lat2, double lon2) {
        double longitude1 = lon1;
        double longitude2 = lon2;
        double latitude1 = Math.toRadians(lat1);
        double latitude2 = Math.toRadians(lat2);
        double longDiff = Math.toRadians(longitude2 - longitude1);
        double y = Math.sin(longDiff) * Math.cos(latitude2);
        double x = Math.cos(latitude1) * Math.sin(latitude2)
                - Math.sin(latitude1) * Math.cos(latitude2) * Math.cos(longDiff);

        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    public static double bearing(Coordinates coordinates1, Coordinates coordinates2) {
        return bearing(coordinates1.getLatitude(), coordinates1.getLongitude(), coordinates2.getLatitude(),
                coordinates2.getLongitude());
    }

    public static double calculateTurnAngle(Coordinates a, Coordinates b, Coordinates c) {
        // Vector BA (from B to A)
        double v1x = a.getLongitude() - b.getLongitude();
        double v1y = a.getLatitude() - b.getLatitude();

        // Vector BC (from B to C)
        double v2x = c.getLongitude() - b.getLongitude();
        double v2y = c.getLatitude() - b.getLatitude();

        // Normalization (Magnitude)
        double mag1 = Math.sqrt(v1x * v1x + v1y * v1y);
        double mag2 = Math.sqrt(v2x * v2x + v2y * v2y);

        if (mag1 == 0 || mag2 == 0)
            return 180; // Avoid division by zero

        // Avoid division by zero / (mag1 * mag2)
        double dot = (v1x * v2x + v1y * v2y) / (mag1 * mag2);

        // Clamp the value to avoid floating point precision errors with acos
        dot = Math.max(-1.0, Math.min(1.0, dot));

        double angleRadians = Math.acos(dot);

        return Math.toDegrees(angleRadians);
    }

    public static Coordinates interpolate(Coordinates p0, Coordinates p1, Coordinates p2, Coordinates p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;

        double lat = 0.5 * ((2 * p1.getLatitude()) +
                (-p0.getLatitude() + p2.getLatitude()) * t +
                (2 * p0.getLatitude() - 5 * p1.getLatitude() + 4 * p2.getLatitude() - p3.getLatitude()) * t2 +
                (-p0.getLatitude() + 3 * p1.getLatitude() - 3 * p2.getLatitude() + p3.getLatitude()) * t3);

        double lon = 0.5 * ((2 * p1.getLongitude()) +
                (-p0.getLongitude() + p2.getLongitude()) * t +
                (2 * p0.getLongitude() - 5 * p1.getLongitude() + 4 * p2.getLongitude() - p3.getLongitude()) * t2 +
                (-p0.getLongitude() + 3 * p1.getLongitude() - 3 * p2.getLongitude() + p3.getLongitude()) * t3);

        return new Coordinates(lat, lon);
    }

    public static Coordinates interpolateWithTension(Coordinates p0, Coordinates p1, Coordinates p2, Coordinates p3,
            double t,
            double tension) {
        double t2 = t * t;
        double t3 = t2 * t;

        // Tension-based coefficients s = (1 - tension) / 2
        double s = (1.0 - tension) / 2.0;

        double m1 = s * (p2.getLatitude() - p0.getLatitude());
        double m2 = s * (p3.getLatitude() - p1.getLatitude());

        double lat = (2 * t3 - 3 * t2 + 1) * p1.getLatitude() +
                (t3 - 2 * t2 + t) * m1 +
                (-2 * t3 + 3 * t2) * p2.getLatitude() +
                (t3 - t2) * m2;

        m1 = s * (p2.getLongitude() - p0.getLongitude());
        m2 = s * (p3.getLongitude() - p1.getLongitude());

        double lon = (2 * t3 - 3 * t2 + 1) * p1.getLongitude() +
                (t3 - 2 * t2 + t) * m1 +
                (-2 * t3 + 3 * t2) * p2.getLongitude() +
                (t3 - t2) * m2;

        return new Coordinates(lat, lon);
    }

    public static List<List<Coordinates>> getSmoothPath(Coordinates a, Coordinates b, Coordinates c,
            int stepsPerSegment) {
        List<Coordinates> beforeB = new ArrayList<>();
        List<Coordinates> afterB = new ArrayList<>();

        // Catmull-Rom needs 4 points.
        // We virtually extrapolate a point before A and one after C to maintain
        // continuity.
        Coordinates pBeforeA = new Coordinates(
                2 * a.getLatitude() - b.getLatitude(),
                2 * a.getLongitude() - b.getLongitude());

        Coordinates pAfterC = new Coordinates(
                2 * c.getLatitude() - b.getLatitude(),
                2 * c.getLongitude() - b.getLongitude());

        // Segment A -> B
        for (int i = 1; i <= stepsPerSegment; i++) {
            double t = i / (double) (stepsPerSegment + 1);
            beforeB.add(interpolateWithTension(pBeforeA, a, b, c, t, 0d));
        }

        // Segment B -> C
        for (int i = 1; i <= stepsPerSegment; i++) {
            double t = i / (double) (stepsPerSegment + 1);
            afterB.add(interpolateWithTension(a, b, c, pAfterC, t, 0d));
        }

        return List.of(beforeB, afterB);
    }

}
