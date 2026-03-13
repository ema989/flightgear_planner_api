package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

public class NdbDme extends Ndb {

    public NdbDme(String id, String name, Coordinates coordinates, int elevation, String frequency, int range) {
        super(id, name, coordinates, elevation, frequency, range);
    }

    private Dme dme;

    public Dme getDme() {
        return dme;
    }

    public void setDme(Dme dme) {
        Objects.requireNonNull(dme, "dme can't be null");
        this.dme = dme;
    }

    @Override
    public NavAidType getNavAidType() {
        return NavAidType.NDB_DME;
    }

}
