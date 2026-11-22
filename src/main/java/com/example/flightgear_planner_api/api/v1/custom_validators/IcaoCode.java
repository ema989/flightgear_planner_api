package com.example.flightgear_planner_api.api.v1.custom_validators;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;

@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Pattern(regexp = "^[A-Z]{4}$", message = "ICAO code format not valid.")
@Constraint(validatedBy = {})
public @interface IcaoCode {
    String message() default "ICAO code format not valid.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
