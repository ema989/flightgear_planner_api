package com.example.flightgear_planner_api.air_data.dao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.example.flightgear_planner_api.air_data.exceptions.DataSaveException;
import com.example.flightgear_planner_api.air_data.interfaces.DataSaver;

public class LocalDataSaver implements DataSaver {

    private final Path path;

    public LocalDataSaver(Path path) {
        this.path = path;
    }

    @Override
    public void saveXmlFlightPlan(String xmlPlan) throws DataSaveException {
        try {
            Files.writeString(path, xmlPlan, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataSaveException("Error saving flight plan to file", e);
        }
    }

}
