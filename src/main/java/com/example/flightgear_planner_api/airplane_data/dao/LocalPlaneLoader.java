package com.example.flightgear_planner_api.airplane_data.dao;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.springframework.stereotype.Repository;

import com.example.flightgear_planner_api.airplane_data.entities.Plane;
import com.example.flightgear_planner_api.airplane_data.interfaces.PlaneLoader;

@Repository
public class LocalPlaneLoader implements PlaneLoader {

    private final String PLANE_FILE = "src/main/resources/flight_data/fuel_consumption.dat";

    @Override
    @SuppressWarnings("CallToPrintStackTrace")
    public CompletableFuture<List<Plane>> loadPlanes() {
        return CompletableFuture.supplyAsync(() -> {
            List<Plane> planeList = new ArrayList<>();

            try (Stream<String> planeStream = Files.lines(Path.of(PLANE_FILE), Charset.forName("UTF-8"))) {
                planeStream.forEach(line -> {
                    String[] splitted = line.split(" ; ");
                    String[] splittedFuel = splitted[1].split("-");
                    String baseModel;
                    int cruiseSpeed;

                    baseModel = splitted[0];
                    cruiseSpeed = Integer.parseInt(splitted[splitted.length - 1]);
                    planeList.add(
                            new Plane(
                                    baseModel + " [" + splittedFuel[0] + " Kg/h - "
                                            + Math.round(Double.parseDouble(splittedFuel[0]) * 2.205) + " lbs]",
                                    Integer.parseInt(splittedFuel[0]), cruiseSpeed));
                    if (splittedFuel.length > 2)
                        planeList.add(new Plane(
                                baseModel + " [" + splittedFuel[1] + " Kg/h - "
                                        + Math.round(Double.parseDouble(splittedFuel[1]) * 2.205) + " lbs]",
                                Integer.parseInt(splittedFuel[1]), cruiseSpeed));
                });
                planeList.sort((plane_1, plane_2) -> plane_1.getModel().compareTo(plane_2.getModel()));
            } catch (IOException e) {
                e.printStackTrace();
            }

            return planeList;
        });
    }

}
