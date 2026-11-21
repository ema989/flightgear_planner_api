package com.example.flightgear_planner_api.utilities;

public class IntcCalculator {

    private static final double EARTH_RADIUS_NM = 3440.065;

    /**
     * Distanza (NM) dal punto di riferimento (es. SOR) al punto in cui la rotta
     * uscente dal waypoint precedente interseca la radiale del riferimento.
     * Questo e' il valore da scrivere in <distance-nm>.
     *
     * Tutti gli angoli sono in gradi VERI: se i dati sono magnetici, sommare
     * prima la variazione magnetica (est positiva).
     *
     * @param refLat    latitudine del riferimento (gradi)
     * @param refLon    longitudine del riferimento (gradi)
     * @param radialDeg radiale uscente dal riferimento (RadialtoIntercept +
     *                  variazione)
     * @param prevLat   latitudine del waypoint precedente (gradi)
     * @param prevLon   longitudine del waypoint precedente (gradi)
     * @param courseDeg direzione del segmento dal precedente (Hdg_Crs_value +
     *                  variazione)
     * @return distanza in NM, oppure NaN se non esiste un'intersezione valida
     */
    public static double distanceNm(double refLat, double refLon, double radialDeg,
            double prevLat, double prevLon, double courseDeg) {
        double lat1 = Math.toRadians(refLat), lon1 = Math.toRadians(refLon);
        double lat2 = Math.toRadians(prevLat), lon2 = Math.toRadians(prevLon);
        double brng13 = Math.toRadians(radialDeg);
        double brng23 = Math.toRadians(courseDeg);

        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;

        // distanza angolare tra riferimento e waypoint precedente (haversine)
        double dist12 = 2 * Math.asin(Math.sqrt(
                Math.sin(dLat / 2) * Math.sin(dLat / 2)
                        + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2)));
        if (dist12 == 0)
            return Double.NaN;

        // rilevamenti iniziali 1->2 e 2->1
        double brng12 = initialBearing(lat1, lon1, lat2, lon2);
        double brng21 = initialBearing(lat2, lon2, lat1, lon1);

        double alpha1 = normalize(brng13 - brng12); // angolo in 1
        double alpha2 = normalize(brng21 - brng23); // angolo in 2

        // casi degenerati: rotte coincidenti o intersezione ambigua
        if (Math.sin(alpha1) == 0 && Math.sin(alpha2) == 0)
            return Double.NaN;
        if (Math.sin(alpha1) * Math.sin(alpha2) < 0)
            return Double.NaN;

        double alpha3 = Math.acos(-Math.cos(alpha1) * Math.cos(alpha2)
                + Math.sin(alpha1) * Math.sin(alpha2) * Math.cos(dist12));

        double dist13 = Math.atan2(
                Math.sin(dist12) * Math.sin(alpha1) * Math.sin(alpha2),
                Math.cos(alpha2) + Math.cos(alpha1) * Math.cos(alpha3));

        // negativo = l'intersezione sta sulla radiale opposta
        if (dist13 < 0)
            return Double.NaN;

        return dist13 * EARTH_RADIUS_NM;
    }

    /**
     * Per i waypoint DmeIntc: vola la rotta courseDeg dal waypoint precedente
     * finche' la distanza dal riferimento raggiunge dmeNm. Restituisce la RADIALE
     * VERA (gradi 0-360) dal riferimento al punto di arrivo, da scrivere in
     * <radial-deg>. In <distance-nm> va scritto direttamente dmeNm.
     *
     * Gli angoli sono VERI: se Hdg_Crs_value e' magnetico, sommare prima la
     * variazione magnetica (est positiva).
     *
     * @return radiale in gradi, oppure NaN se la rotta non raggiunge mai dmeNm
     */
    public static double radialForDmeIntercept(double refLat, double refLon,
            double prevLat, double prevLon,
            double courseDeg, double dmeNm) {
        double latR = Math.toRadians(refLat), lonR = Math.toRadians(refLon);
        double latP = Math.toRadians(prevLat), lonP = Math.toRadians(prevLon);
        double theta = Math.toRadians(courseDeg);
        double dRad = dmeNm / EARTH_RADIUS_NM;

        // distanza angolare precedente -> riferimento
        double dPR = 2 * Math.asin(Math.sqrt(
                Math.pow(Math.sin((latR - latP) / 2), 2)
                        + Math.cos(latP) * Math.cos(latR) * Math.pow(Math.sin((lonR - lonP) / 2), 2)));

        // caso particolare: si parte dal riferimento stesso (es. CH -> DmeIntc CH).
        // Il punto d'arrivo e' sulla rotta uscente, quindi radiale = rotta.
        if (dPR < 1e-9) {
            return Math.toDegrees(normalize(theta));
        }

        double thetaPR = initialBearing(latP, lonP, latR, lonR);

        // distanza trasversale (cross-track) del riferimento dalla rotta
        double xt = Math.asin(Math.sin(dPR) * Math.sin(thetaPR - theta));
        if (Math.abs(xt) > dRad)
            return Double.NaN; // la rotta non arriva a dmeNm

        // distanza lungo la rotta fino al punto piu' vicino al riferimento
        double at = Math.acos(Math.cos(dPR) / Math.cos(xt));
        if (Math.cos(thetaPR - theta) < 0)
            at = -at; // il riferimento e' "dietro"

        // i due punti a distanza dmeNm dal riferimento: at -/+ dAt
        double dAt = Math.acos(Math.cos(dRad) / Math.cos(xt));
        double s1 = at - dAt, s2 = at + dAt;

        // primo punto raggiunto volando in avanti (distanza lungo rotta > 0)
        double s;
        if (s1 > 1e-9)
            s = s1;
        else if (s2 > 1e-9)
            s = s2;
        else
            return Double.NaN;

        // coordinate del punto d'arrivo
        double latA = Math.asin(Math.sin(latP) * Math.cos(s)
                + Math.cos(latP) * Math.sin(s) * Math.cos(theta));
        double lonA = lonP + Math.atan2(Math.sin(theta) * Math.sin(s) * Math.cos(latP),
                Math.cos(s) - Math.sin(latP) * Math.sin(latA));

        // radiale = rilevamento dal riferimento al punto d'arrivo
        return Math.toDegrees(initialBearing(latR, lonR, latA, lonA));
    }

    private static double initialBearing(double lat1, double lon1, double lat2, double lon2) {
        double y = Math.sin(lon2 - lon1) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(lon2 - lon1);
        return normalize(Math.atan2(y, x));
    }

    private static double normalize(double rad) {
        double twoPi = 2 * Math.PI;
        return ((rad % twoPi) + twoPi) % twoPi;
    }

}
