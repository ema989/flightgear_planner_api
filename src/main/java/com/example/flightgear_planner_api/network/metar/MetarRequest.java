package com.example.flightgear_planner_api.network.metar;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;

import com.example.flightgear_planner_api.network.metar.entities.MetarData;
import com.example.flightgear_planner_api.network.metar.entities.MetarHttpResponse;
import com.example.flightgear_planner_api.network.metar.interfaces.MetarMultipleRequestCallback;
import com.example.flightgear_planner_api.network.metar.interfaces.MetarSingleRequestCallback;
import com.example.flightgear_planner_api.utilities.JsonUtility;

public class MetarRequest {

    @Autowired
    private static JsonUtility jsonUtility;

    public static MetarHttpResponse getMetarData(String icao) {
        Objects.requireNonNull(icao, "icao can't be null");

        try {
            String url = "https://aviationweather.gov/api/data/metar?ids=" + icao + "&format=json";
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            return new MetarHttpResponse(response.statusCode(), response.body());
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void getMetarData(String icao, MetarSingleRequestCallback callback) {
        Objects.requireNonNull(icao, "icao can't be null");
        Objects.requireNonNull(callback, "callback can't be null");

        try {
            String url = "https://aviationweather.gov/api/data/metar?ids=" + icao + "&format=json";
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String resBody = response.body();

            switch (statusCode) {
                case 200 -> callback.onMetarReceived(jsonUtility.fromJson(resBody, MetarData[].class)[0]);
                case 400 -> callback.onInputValidationErrors();
            }
        } catch (IOException | InterruptedException e) {
            callback.onException(e);
        }
    }

    public static void getMetarData(Iterable<String> icaos, MetarMultipleRequestCallback callback) {
        Objects.requireNonNull(icaos, "icaos can't be null");
        Objects.requireNonNull(callback, "callback can't be null");

        try {
            String icaoSequence = String.join(",", icaos).toUpperCase();
            String url = "https://aviationweather.gov/api/data/metar?ids=" + icaoSequence + "&format=json";
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String resBody = response.body();

            switch (statusCode) {
                case 200 -> callback.onMetarReceived(List.of(jsonUtility.fromJson(resBody, MetarData[].class)));
                case 400 -> callback.onInputValidationErrors();
            }
        } catch (IOException | InterruptedException e) {
            callback.onException(e);
        }
    }

}
