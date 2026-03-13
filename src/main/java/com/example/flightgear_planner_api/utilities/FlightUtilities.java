package com.example.flightgear_planner_api.utilities;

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
        // m/s version
        // return machSpeed * calculateSoundSpeed(altitudeFt);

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
     * @param climbTime         time in h
     * @param cruiseTime        time in h
     * @param descendTime       time in h
     * @return FuelData object with ammounts in lbs
     */
    public static FuelData calculateFuelAmmount(double hourlyConsumption, double climbTime, double cruiseTime,
            double descendTime) {
        double taxi = hourlyConsumption * 0.15 * 0.25;
        double climb = hourlyConsumption * 1.25 * (climbTime * 1.1); // 1.1 is overhead.
        double cruise = hourlyConsumption * cruiseTime;
        double descend = hourlyConsumption * 0.6 * descendTime;
        double contingency = (climb + cruise + descend) * 0.05;
        double reserve = hourlyConsumption * 0.5;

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

        public double getTaxiAmmount() {
            return taxi;
        }

        public double getClimbAmmount() {
            return climb;
        }

        public double getCruiseAmmount() {
            return cruise;
        }

        public double getDescendAmmount() {
            return descend;
        }

        public double getContingencyAmmount() {
            return contingency;
        }

        public double getReserveAmmount() {
            return reserve;
        }

        public double getTotalAmmount() {
            return taxi + climb + cruise + descend + contingency + reserve;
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
            builder.append("\tTotal -> ").append(getTotalAmmount()).append("\n");

            return builder.toString();
        }

    }

}