package com.example.flightgear_planner_api.network.metar.entities;

import java.util.Optional;

import com.example.flightgear_planner_api.network.metar.enums.Coverage;

public class CloudLayer {

    // Cover coverage [Allowed values: CLR, CAVOK, FEW, SCT, BKN, OVC, OVX]
    private String cover;

    // Cloud base in feet
    private Integer base;

    // Cloud top in feet
    private Integer top;

    public Optional<Coverage> getCoverage() {
        return (cover == null || cover.isEmpty()) ? Optional.empty() : Optional.of(Coverage.valueOf(cover));
    }

    public Optional<Integer> getBase() {
        return base == null ? Optional.empty() : Optional.of(base);
    }

    public Optional<Integer> getTop() {
        return top == null ? Optional.empty() : Optional.of(top);
    }

    public String getLayerReport() {
        StringBuilder builder = new StringBuilder();

        builder.append("\tCoverage: ");
        getCoverage().ifPresentOrElse(c -> builder.append(c.toString()).append("\n"), () -> builder.append("N/A\n"));

        builder.append("\tBase: ");
        getBase().ifPresentOrElse(b -> builder.append(b).append(" ft\n"), () -> builder.append("N/A\n"));

        builder.append("\tTop: ");
        getTop().ifPresentOrElse(t -> builder.append(t).append(" ft\n"), () -> builder.append("N/A\n"));

        return builder.toString().stripTrailing();
    }

    @Override
    public String toString() {
        return "CloudLayer [cover=" + cover + ", base=" + base + ", top=" + top + "]";
    }

}
