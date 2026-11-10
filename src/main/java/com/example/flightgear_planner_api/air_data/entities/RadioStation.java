package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

public class RadioStation {

    private String denomination;
    private String frequency;

    public RadioStation(String denomination, String frequency) {
        Objects.requireNonNull(denomination, "denomination can't be null");
        Objects.requireNonNull(frequency, "frequency can't be null");

        if (denomination.isBlank())
            throw new IllegalArgumentException("denomination can't be blank");
        if (frequency.isBlank())
            throw new IllegalArgumentException("frequency can't be blank");

        setDenomination(denomination);
        setFrequency(frequency);
    }

    private void setDenomination(String denomination) {
        if (denomination.isBlank())
            throw new IllegalArgumentException("denomination can't be blank");
        this.denomination = denomination;
    }

    private void setFrequency(String frequency) {
        if (frequency.isBlank())
            throw new IllegalArgumentException("frequency can't be blank");
        this.frequency = parseIntegerFrequency(frequency);
    }

    public String getDenomination() {
        return denomination;
    }

    public String getFrequency() {
        return frequency;
    }

    @Override
    public String toString() {
        return denomination + ": " + frequency;
    }

    public static String parseIntegerFrequency(String frequency) {
        Objects.requireNonNull(frequency, "frequency can't be null");

        if (frequency.isBlank())
            throw new IllegalArgumentException("frequency can't be blank");

        if (!(frequency.matches("^[0-9]{3,4}$") || frequency.matches("^[0-9]{5}$")))
            throw new IllegalArgumentException("frequency \"" + frequency + "\" isn't valid");

        if (frequency.length() == 3)
            return frequency;
        else
            return frequency.substring(0, 3) + "." + frequency.substring(3);
    }

}
