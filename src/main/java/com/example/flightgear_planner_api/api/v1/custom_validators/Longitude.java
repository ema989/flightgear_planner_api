package com.example.flightgear_planner_api.api.v1.custom_validators;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = LongitudeValidator.class)
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface Longitude {

    String message() default "The specified longitude value is invalid. The value must be between -180 and 180.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
