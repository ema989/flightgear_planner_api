package com.example.flightgear_planner_api.utilities;

import com.example.flightgear_planner_api.dto.FuelDataDTO;

public final class FlightUtilities {

    /*
     * TAS: true air speed
     * GS: ground speed
     * IAS: indicated air speed
     * 
     * -> TAS = GS if the wind speed is zero.
     */

    /******************
     * SPEEDS SECTION *
     ******************/

    public static int parseTasSpeed(String speed) throws NumberFormatException {
        if (!speed.matches("^[0-9]{2,}$"))
            throw new NumberFormatException("speed format is not valid.");

        return Integer.parseInt(speed);
    }

    public static int parseMachToTasSpeed(String speed, int altitudeFt) throws NumberFormatException {
        if (!speed.matches("^[0-9].[0-9]+$"))
            throw new NumberFormatException("speed format is not valid.");

        return (int) Math.round(convertMachToTas(Double.parseDouble(speed), altitudeFt));
    }

    public static int parseAltitudeFt(String altitude) throws NumberFormatException {
        if (!altitude.matches("^(?:[0-9]{3,}|FL[0-9]+)$"))
            throw new NumberFormatException("altitude format is not valid.");

        if (altitude.matches("^[0-9]{3,}$"))
            return Integer.parseInt(altitude);
        else
            return Integer.parseInt(altitude.substring(2)) * 100;
    }

    public static double convertMachToTas(double machSpeed, int altitudeFt) {
        // * 0.000539957 * 3600 to convert m/s to nm/h
        return machSpeed * calculateSoundSpeed(altitudeFt) * 0.000539957 * 3600;
    }

    private static double calculateSoundSpeed(int altitudeFt) {
        // Temperature must be Kelvin (°c + 273.15)
        // return is m/s
        return Math.sqrt(1.4 * 287.053 * (calculateIcaoTemperature(altitudeFt) + 273.15));
    }

    private static double calculateIcaoTemperature(int altitudeFt) {
        double altitudeKm = altitudeFt / 3280.84;

        if (altitudeKm < 11)
            return 15 - (6.5 * altitudeKm);
        else if (altitudeKm >= 11 && altitudeKm < 20)
            return -56.5;
        else if (altitudeKm >= 20 && altitudeKm < 32)
            return -56.5 + (0.1 * (altitudeKm - 20));
        else
            return -44.5;
    }

    /****************
     * TIME SECTION *
     ****************/

    public static String parseHourTime(double time_h) {
        int hours = (int) time_h;
        double rest = (time_h - hours) * 60;
        int minutes = (int) rest;
        int seconds = (int) ((rest - minutes) * 60);

        return hours + "h " + minutes + "m " + seconds + "s";
    }

    /****************
     * FUEL SECTION *
     ****************/

    /**
     * @param hourlyConsumption plane consumption in lbs/h
     * @param climbTime_h       time in h
     * @param cruiseTime_h      time in h
     * @param descendTime_h     time in h
     * @return FuelData object with ammounts in lbs
     */
    public static FuelData calculateFuelAmount(double hourlyConsumption, double climbTime_h, double cruiseTime_h,
            double descendTime_h) {
        double taxi = hourlyConsumption * 0.15 * 0.25;
        double climb = hourlyConsumption * 1.25 * (climbTime_h * 1.1); // 1.1 is overhead.
        double cruise = hourlyConsumption * cruiseTime_h;
        double descend = hourlyConsumption * 0.6 * descendTime_h;
        double contingency = (climb + cruise + descend) * 0.05;
        double reserve = hourlyConsumption * 0.5;

        return new FuelData(taxi, climb, cruise, descend, contingency, reserve);
    }

    public static FuelData calculateFuelAmount(double cruiseLen, double vRef, double vActual, double cruiseAlt,
            double clbRatio, double dscRatio, double baseHourlyConsumption) {
        double climbTime_h = (clbRatio == 0) ? 0 : cruiseAlt / (clbRatio * 60);
        double descendTime_h = (dscRatio == 0) ? 0 : cruiseAlt / (dscRatio * 60);
        double climbLen = (vActual * 0.75) * climbTime_h;
        double descendLen = (vActual * 0.85) * descendTime_h;
        double realCruiseLen = cruiseLen - climbLen - descendLen;
        double cruiseTime_h = realCruiseLen / vActual;

        // Calcoliamo il fattore di correzione basato sulla velocità.
        // Se vActual > vRef, il consumo orario aumenta.
        double speedFactor = Math.pow(vActual / vRef, 2);
        double actualCruiseConsumption = baseHourlyConsumption * speedFactor;

        double taxi = baseHourlyConsumption * 0.15 * 0.25;
        double climb = baseHourlyConsumption * 1.25 * (climbTime_h * 1.1);
        double cruise = actualCruiseConsumption * cruiseTime_h;
        double descend = baseHourlyConsumption * 0.6 * descendTime_h;

        double contingency = (climb + cruise + descend) * 0.05;
        double reserve = baseHourlyConsumption * 0.5;

        return new FuelData(taxi, climb, cruise, descend, contingency, reserve);
    }

    /**
     * @param baseHourlyConsumption consumo nominale in lbs/h (es. a velocità di
     *                              crociera standard)
     * @param vRef                  velocità di riferimento per il consumo base (es.
     *                              200 kts)
     * @param vActual               velocità pianificata per il volo (es. 250 kts)
     *                              ... altri parametri
     */
    public static FuelData calculateFuelAmount(double baseHourlyConsumption, double vRef, double vActual,
            double climbTime_h, double cruiseTime_h, double descendTime_h) {

        // Calcoliamo il fattore di correzione basato sulla velocità.
        // Se vActual > vRef, il consumo orario aumenta.
        double speedFactor = Math.pow(vActual / vRef, 2);
        double actualCruiseConsumption = baseHourlyConsumption * speedFactor;

        double taxi = baseHourlyConsumption * 0.15 * 0.25;
        double climb = baseHourlyConsumption * 1.25 * (climbTime_h * 1.1);

        // Usiamo il consumo corretto per la crociera
        double cruise = actualCruiseConsumption * (cruiseTime_h - climbTime_h - descendTime_h);

        double descend = baseHourlyConsumption * 0.6 * descendTime_h;
        double contingency = (climb + cruise + descend) * 0.05;
        double reserve = baseHourlyConsumption * 0.5;

        return new FuelData(taxi, climb, cruise, descend, contingency, reserve);
    }

    public static class FuelData {

        private final double taxi;
        private final double climb;
        private final double cruise;
        private final double descend;
        private final double contingency;
        private final double reserve;

        private FuelData(double taxi, double climb, double cruise, double descend, double contingency, double reserve) {
            this.taxi = taxi;
            this.climb = climb;
            this.cruise = cruise;
            this.descend = descend;
            this.contingency = contingency;
            this.reserve = reserve;
        }

        public double getTaxiAmount() {
            return taxi;
        }

        public double getClimbAmount() {
            return climb;
        }

        public double getCruiseAmount() {
            return cruise;
        }

        public double getDescendAmount() {
            return descend;
        }

        public double getContingencyAmount() {
            return contingency;
        }

        public double getReserveAmount() {
            return reserve;
        }

        public double getTotalAmount() {
            return taxi + climb + cruise + descend + contingency + reserve;
        }

        public FuelDataDTO toDTO() {
            return new FuelDataDTO(taxi, climb, cruise, descend, contingency, reserve, getTotalAmount());
        }

        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder();

            builder.append("Fuel ammounts:\n");
            builder.append("\tTaxi -> ").append(taxi).append("\n");
            builder.append("\tClimb -> ").append(climb).append("\n");
            builder.append("\tCruise -> ").append(cruise).append("\n");
            builder.append("\tDescend -> ").append(descend).append("\n");
            builder.append("\tContingency -> ").append(contingency).append("\n");
            builder.append("\tReserve -> ").append(reserve).append("\n");
            builder.append("\tTotal -> ").append(getTotalAmount()).append("\n");

            return builder.toString();
        }

    }

}