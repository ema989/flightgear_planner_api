package com.example.flightgear_planner_api.network.metar.interfaces;

import java.util.List;

import com.example.flightgear_planner_api.network.metar.entities.MetarData;

public interface MetarMultipleRequestCallback {

    void onMetarReceived(List<MetarData> metarList);

    void onInputValidationErrors();

    void onException(Exception e);

}
