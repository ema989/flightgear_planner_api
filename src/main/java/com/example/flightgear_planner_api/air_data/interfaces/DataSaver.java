package com.example.flightgear_planner_api.air_data.interfaces;

import com.example.flightgear_planner_api.air_data.exceptions.DataSaveException;

public interface DataSaver {
    void saveXmlFlightPlan(String xmlPlan) throws DataSaveException;
}
