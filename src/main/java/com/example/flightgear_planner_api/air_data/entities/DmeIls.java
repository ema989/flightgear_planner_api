package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

public class DmeIls extends Dme {

    private String icao;
    private String runway;

    public DmeIls(String id, String name, Coordinates coordinates, int elevation, String frequency, int minimumRange,
            double bias, String icao, String runway) {
        super(id, name, coordinates, elevation, frequency, minimumRange, bias, null, null);

        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(runway, "runway can't be null");

        if (icao.isBlank())
            throw new IllegalArgumentException("icao can't be blank");
        if (runway.isBlank())
            throw new IllegalArgumentException("runway can't be blank");

        this.icao = icao;
        this.runway = runway;
    }

    public String getIcao() {
        return icao;
    }

    public String getRunway() {
        return runway;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.DME;
    }

    @Override
    public DmeType getType() {
        return DmeType.ILS_DME;
    }

}
