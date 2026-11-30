package com.example.flightgear_planner_api.api.v1.custom_validators;

import jakarta.annotation.Nonnull;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class LatitudeValidator implements ConstraintValidator<Latitude, Double> {

    @Override
    public boolean isValid(@Nonnull Double value, ConstraintValidatorContext context) {
        if (value >= -90d && value <= 90d)
            return true;
        return false;
    }

}
