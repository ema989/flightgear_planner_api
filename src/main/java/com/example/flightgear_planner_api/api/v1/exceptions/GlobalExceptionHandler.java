package com.example.flightgear_planner_api.api.v1.exceptions;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.UnsatisfiedServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleMethodValidation(HandlerMethodValidationException ex) {
        String detail = ex.getValueResults().stream()
                .flatMap(result -> {
                    String paramName = result.getMethodParameter().getParameterName();
                    Object invalidValue = result.getArgument();

                    return result.getResolvableErrors().stream()
                            .map(error -> formatValidationError(paramName, invalidValue, error));
                })
                .collect(Collectors.joining("; "));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                detail.isBlank() ? "One or more request parameters are invalid" : detail);

        problem.setTitle("Validation error");
        problem.setType(URI.create("https://api.example.com/errors/constraint-violation"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[HANDLER METHOD VALIDATION EXCEPTION]\nDetail: {}\nStack trace: {}", detail, ex.toString());

        return problem;
    }

    private String formatValidationError(String paramName, Object invalidValue, MessageSourceResolvable error) {
        String message = error.getDefaultMessage();
        String target = (paramName != null && !paramName.isBlank()) ? paramName : "parameter";

        if (invalidValue == null)
            return String.format("[%s] %s", target, message);
        return String.format("[%s] %s (received: %s)", target, message, invalidValue);
    }

    @ExceptionHandler(UnsatisfiedServletRequestParameterException.class)
    public ProblemDetail handleUnsatisfiedParameter(UnsatisfiedServletRequestParameterException ex) {
        String alternatives = ex.getParamConditionGroups().stream()
                .map(group -> String.join(" + ", group))
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" or "));

        String detail = alternatives.isBlank()
                ? ex.getMessage()
                : String.format("Provide a valid parameter combination: %s", alternatives);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                detail);
        problem.setTitle("Missing or invalid request parameters");
        problem.setType(URI.create("https://api.example.com/errors/unsatisfied-parameter"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[UNSATISFIED SERVLET REQUEST PARAMETER EXCEPTION]\nDetail: {}\nStack trace: {}", detail,
                ex.toString());

        return problem;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail handleNoResourceFound(NoResourceFoundException ex) {
        String detail = String.format("No resource found for path '/%s'", ex.getResourcePath());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                detail);
        problem.setTitle("Resource not found");
        problem.setType(URI.create("https://api.example.com/errors/resource-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[NO RESOURCE FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", detail, ex.toString());

        return problem;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParameter(MissingServletRequestParameterException ex) {
        String paramType = (ex.getParameterType() != null)
                ? ex.getParameterType()
                : "unknown";

        String detail = String.format(
                "Required request parameter '%s' of type %s is missing",
                ex.getParameterName(),
                paramType);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                detail);
        problem.setTitle("Missing request parameter");
        problem.setType(URI.create("https://api.example.com/errors/missing-parameter"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[MISSING SERVLET REQUEST PARAMETER EXCEPTION]\nDetail: {}\nStack trace: {}", detail, ex.toString());

        return problem;
    }

    @ExceptionHandler(LandingZoneNotFoundException.class)
    public ProblemDetail handleRunwayNotFound(LandingZoneNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("Runway not found");
        problem.setType(URI.create("https://api.example.com/errors/rnw-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[LANDING ZONE NOT FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

    @ExceptionHandler(IcaoCodeNotFoundException.class)
    public ProblemDetail handleIcaoNotFound(IcaoCodeNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("ICAO not found");
        problem.setType(URI.create("https://api.example.com/errors/icao-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[ICAO CODE NOT FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

    @ExceptionHandler(SidNotFoundException.class)
    public ProblemDetail handleSidNotFound(SidNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("SID not found");
        problem.setType(URI.create("https://api.example.com/errors/sid-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[SID NOT FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

    @ExceptionHandler(StarNotFoundException.class)
    public ProblemDetail handleStarNotFound(StarNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("STAR not found");
        problem.setType(URI.create("https://api.example.com/errors/star-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[STAR NOT FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

    @ExceptionHandler(ApproachNotFoundException.class)
    public ProblemDetail handleApproachNotFound(ApproachNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());

        problem.setTitle("Approach not found");
        problem.setType(URI.create("https://api.example.com/errors/approach-not-found"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[APPROACH NOT FOUND EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

    @ExceptionHandler(ParseException.class)
    public ProblemDetail handleParseException(ParseException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());

        problem.setTitle("Parse exception");
        problem.setType(URI.create("https://api.example.com/errors/parse-exception"));
        problem.setProperty("timestamp", Instant.now());

        log.warn("[PARSE EXCEPTION]\nDetail: {}\nStack trace: {}", ex.getMessage(), ex.toString());

        return problem;
    }

}
