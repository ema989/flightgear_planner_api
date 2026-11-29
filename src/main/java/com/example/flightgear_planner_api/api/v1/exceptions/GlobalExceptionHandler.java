package com.example.flightgear_planner_api.api.v1.exceptions;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(this::toViolationDetail)
                .toList();

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "One or more request parameters are invalid");
        problem.setTitle("Validation error");
        problem.setType(URI.create("https://api.example.com/errors/constraint-violation"));
        problem.setProperty("errors", violations);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    private Map<String, String> toViolationDetail(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        String field = path.contains(".")
                ? path.substring(path.lastIndexOf('.') + 1)
                : path;

        return Map.of(
                "field", field,
                "message", violation.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String paramName = ex.getName();
        Object invalidValue = ex.getValue();
        Class<?> requiredType = ex.getRequiredType();

        String detail = (requiredType != null)
                ? String.format("The parameter '%s' has an invalid value ('%s'). Expected type: %s.",
                        paramName, invalidValue, requiredType.getSimpleName())
                : String.format("The parameter '%s' has an invalid value ('%s').",
                        paramName, invalidValue);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle("Invalid parameter type");
        problem.setType(URI.create("https://api.example.com/errors/type-mismatch"));
        problem.setProperty("parameter", paramName);
        problem.setProperty("invalidValue", invalidValue);
        if (requiredType != null) {
            problem.setProperty("expectedType", requiredType.getSimpleName());
        }
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    @ExceptionHandler(LandingZoneNotFoundException.class)
    public ProblemDetail handleRunwayNotFound(LandingZoneNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("Runway not found");
        problem.setType(URI.create("https://api.example.com/errors/rnw-not-found"));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    @ExceptionHandler(IcaoCodeNotFoundException.class)
    public ProblemDetail handleIcaoNotFound(IcaoCodeNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("ICAO not found");
        problem.setType(URI.create("https://api.example.com/errors/icao-not-found"));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    @ExceptionHandler(SidNotFoundException.class)
    public ProblemDetail handleSidNotFound(SidNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("SID not found");
        problem.setType(URI.create("https://api.example.com/errors/sid-not-found"));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    @ExceptionHandler(StarNotFoundException.class)
    public ProblemDetail handleStarNotFound(StarNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("STAR not found");
        problem.setType(URI.create("https://api.example.com/errors/star-not-found"));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    @ExceptionHandler(ApproachNotFoundException.class)
    public ProblemDetail handleApproachNotFound(ApproachNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("Approach not found");
        problem.setType(URI.create("https://api.example.com/errors/approach-not-found"));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

}
