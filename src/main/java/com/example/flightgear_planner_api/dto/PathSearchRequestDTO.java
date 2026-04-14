package com.example.flightgear_planner_api.dto;

public record PathSearchRequestDTO(
        String icaoDep,
        String depLnz,
        String sid,
        String sidTr,
        String icaoArr,
        String arrLnz,
        String star,
        String starTr,
        String approach,
        String approachTr,
        String airwayType,
        String pathAlgorithm) {

    @Override
    public String toString() {
        return "PathSearchRequestDTO [icaoDep=" + icaoDep + ", depLnz=" + depLnz + ", sid=" + sid + ", sidTr=" + sidTr
                + ", icaoArr=" + icaoArr + ", arrLnz=" + arrLnz + ", star=" + star + ", starTr=" + starTr
                + ", approach=" + approach + ", approachTr=" + approachTr + ", airwayType=" + airwayType
                + ", pathAlgorithm=" + pathAlgorithm + "]";
    }

}
