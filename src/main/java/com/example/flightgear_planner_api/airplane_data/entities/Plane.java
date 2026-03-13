package com.example.flightgear_planner_api.airplane_data.entities;

import java.util.Objects;

public class Plane {

    private String model;
    private int fuelFlow;

    public Plane(String model, int fuelFlow) {
        Objects.requireNonNull(model, "model can't be null");

        if (model.isEmpty())
            throw new IllegalArgumentException("model can't be empty");
        if (fuelFlow <= 0)
            throw new IllegalArgumentException("fuelFlow can't be zero or negative");

        this.model = model;
        this.fuelFlow = fuelFlow;
    }

    public String getModel() {
        return model;
    }

    public int getFuelFlow_Kg() {
        return fuelFlow;
    }

    public int getFuelFlow_lbs() {
        return (int) Math.round(fuelFlow * 2.205);
    }

    @Override
    public String toString() {
        return "Plane [model=" + model + ", fuelFlow=" + fuelFlow + "]";
    }

}
