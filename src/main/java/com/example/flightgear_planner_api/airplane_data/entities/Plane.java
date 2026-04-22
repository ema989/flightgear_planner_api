package com.example.flightgear_planner_api.airplane_data.entities;

import java.util.Objects;

public class Plane {

    private String model;
    private int fuelFlow;
    private int cruiseSpeed;

    public Plane(String model, int fuelFlow, int cruiseSpeed) {
        Objects.requireNonNull(model, "model can't be null");

        if (model.isEmpty())
            throw new IllegalArgumentException("model can't be empty");
        if (fuelFlow <= 0)
            throw new IllegalArgumentException("fuelFlow can't be zero or negative");
        if (cruiseSpeed <= 0)
            throw new IllegalArgumentException("cruiseSpeed can't be zero or negative");

        this.model = model;
        this.fuelFlow = fuelFlow;
        this.cruiseSpeed = cruiseSpeed;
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

    public int getCruiseSpeed() {
        return cruiseSpeed;
    }

    @Override
    public String toString() {
        return "Plane [model=" + model + ", fuelFlow=" + fuelFlow + "]";
    }

}
