package com.example.flightgear_planner_api.dto;

public class PathSearchRequestDTO {

    public String icaoDep;
    public String depLnz;
    public String sid;
    public String sidTr;
    public String icaoArr;
    public String arrLnz;
    public String star;
    public String starTr;
    public String approach;
    public String approachTr;
    public String airwayType;
    public String pathAlgorithm;

    @Override
    public String toString() {
        return "PathSearchDTO [icaoDep=" + icaoDep + ", depLnz=" + depLnz + ", sid=" + sid + ", sidTr=" + sidTr
                + ", icaoArr=" + icaoArr + ", arrLnz=" + arrLnz + ", star=" + star + ", starTr=" + starTr
                + ", approach=" + approach + ", approachTr=" + approachTr + ", airwayType=" + airwayType
                + ", pathAlgorithm=" + pathAlgorithm + "]";
    }

}
