package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

public class VorDme extends Vor {

    private Dme dme;

    public VorDme(String id, String name, Coordinates coordinates, int elevation, String frequency, int range,
            double magneticVariation) {
        super(id, name, coordinates, elevation, frequency, range, magneticVariation);
    }

    public Dme getDme() {
        return dme;
    }

    public void setDme(Dme dme) {
        Objects.requireNonNull(dme, "dme can't be null");
        this.dme = dme;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.VOR_DME;
    }

}
