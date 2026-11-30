package com.example.flightgear_planner_api.api.v1.custom_validators;

import jakarta.annotation.Nonnull;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RangeValidator implements ConstraintValidator<Range, Integer> {

    @Override
    public boolean isValid(@Nonnull Integer value, ConstraintValidatorContext context) {
        return value > 0 ? true : false;
    }

}
