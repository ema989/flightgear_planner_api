package com.example.flightgear_planner_api.network.metar.entities;

public class MetarHttpResponse {

    private int statusCode;
    private String body;

    public MetarHttpResponse(int statusCode, String body) {
        this.statusCode = statusCode;
        this.body = body;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getBody() {
        return body;
    }

}
