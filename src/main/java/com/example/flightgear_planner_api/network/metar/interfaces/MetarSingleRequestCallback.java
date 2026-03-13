package com.example.flightgear_planner_api.network.metar.interfaces;

import com.example.flightgear_planner_api.network.metar.entities.MetarData;

public interface MetarSingleRequestCallback {
    void onMetarReceived(MetarData metar);

    void onInputValidationErrors();

    void onException(Exception e);
}
