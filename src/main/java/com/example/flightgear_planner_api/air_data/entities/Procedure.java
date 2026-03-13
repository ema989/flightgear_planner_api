package com.example.flightgear_planner_api.air_data.entities;

import java.util.List;
import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;

public class Procedure {

    private final String ICAOcode;
    private List<Sid> sidList = null;
    private List<Star> starList = null;
    private List<Approach> approachList = null;

    public Procedure(String ICAOcode, List<Sid> sidList, List<Star> starList, List<Approach> approachList) {
        Objects.requireNonNull(ICAOcode, "ICAOcode can't be null");

        this.ICAOcode = ICAOcode;
        if (sidList != null && !sidList.isEmpty())
            this.sidList = sidList;
        if (starList != null && !starList.isEmpty())
            this.starList = starList;
        if (approachList != null && !approachList.isEmpty())
            this.approachList = approachList;
    }

    public List<Sid> getSidList() {
        return sidList == null ? List.of() : sidList;
    }

    public List<Star> getStarList() {
        return starList == null ? List.of() : starList;
    }

    public List<Approach> getApproachList() {
        return approachList == null ? List.of() : approachList;
    }

    public String getICAOcode() {
        return ICAOcode;
    }

    public static class Sid {

        private String name;
        private List<String> runways;
        private List<ProcedureWaypoint> waypointList;
        private List<SidTransition> sidTransitionList = null;
        private List<RunwayTransition> runwayTransitionList = null;

        public Sid(String name, List<String> runways, List<ProcedureWaypoint> waypointList,
                List<SidTransition> sidTransitionList,
                List<RunwayTransition> runwayTransitionList) {
            Objects.requireNonNull(name, "name can't be null");
            Objects.requireNonNull(runways, "runways can't be null");
            Objects.requireNonNull(waypointList, "waypointList can't be null");

            if (runways.isEmpty())
                throw new IllegalArgumentException("runways can't be empty");

            this.name = name;
            this.runways = runways;
            this.waypointList = waypointList;
            if (sidTransitionList != null && !sidTransitionList.isEmpty())
                this.sidTransitionList = sidTransitionList;
            if (runwayTransitionList != null && !runwayTransitionList.isEmpty())
                this.runwayTransitionList = runwayTransitionList;
        }

        public String getName() {
            return name;
        }

        public List<String> getRunways() {
            return runways;
        }

        public List<ProcedureWaypoint> getWaypointList() {
            return waypointList;
        }

        public List<SidTransition> getSidTransitionList() {
            return sidTransitionList == null ? List.of() : sidTransitionList;
        }

        public List<RunwayTransition> getRunwayTransitionList() {
            return runwayTransitionList == null ? List.of() : runwayTransitionList;
        }

        public static class SidTransition {

            private final String name;
            private final List<ProcedureWaypoint> waypointList;

            public SidTransition(String name, List<ProcedureWaypoint> waypointList) {
                Objects.requireNonNull(name, "name can't be null");
                Objects.requireNonNull(waypointList, "waypointList can't be null");

                this.name = name;
                this.waypointList = waypointList;
            }

            public String getName() {
                return name;
            }

            public List<ProcedureWaypoint> getWaypointList() {
                return waypointList;
            }

        }

    }

    public static class Star {

        private String name;
        private List<String> runways;
        private List<ProcedureWaypoint> waypointList;
        private List<StarTransition> starTransitionList = null;
        private List<RunwayTransition> runwayTransitionList = null;

        public Star(String name, List<String> runways, List<ProcedureWaypoint> waypointList,
                List<StarTransition> starTransitionList, List<RunwayTransition> runwayTransitionList) {
            Objects.requireNonNull(name, "name can't be null");
            Objects.requireNonNull(runways, "runways can't be null");
            Objects.requireNonNull(waypointList, "waypointList can't be null");

            if (runways.isEmpty())
                throw new IllegalArgumentException("runways can't be empty");

            this.name = name;
            this.runways = runways;
            this.waypointList = waypointList;
            if (starTransitionList != null && !starTransitionList.isEmpty())
                this.starTransitionList = starTransitionList;
            if (runwayTransitionList != null && !runwayTransitionList.isEmpty())
                this.runwayTransitionList = runwayTransitionList;
        }

        public String getName() {
            return name;
        }

        public List<String> getRunways() {
            return runways;
        }

        public List<ProcedureWaypoint> getWaypointList() {
            return waypointList;
        }

        public List<StarTransition> getStarTransitionList() {
            return starTransitionList == null ? List.of() : starTransitionList;
        }

        public List<RunwayTransition> getRunwayTransitionList() {
            return runwayTransitionList == null ? List.of() : runwayTransitionList;
        }

        public static class StarTransition {

            private final String name;
            private final List<ProcedureWaypoint> waypointList;

            public StarTransition(String name, List<ProcedureWaypoint> waypointList) {
                Objects.requireNonNull(name, "name can't be null");
                Objects.requireNonNull(waypointList, "waypointList can't be null");

                this.name = name;
                this.waypointList = waypointList;
            }

            public String getName() {
                return name;
            }

            public List<ProcedureWaypoint> getWaypointList() {
                return waypointList;
            }

        }

    }

    public static class Approach {

        private final String name;
        private final List<ProcedureWaypoint> waypointList;
        private List<ApproachTransition> approachTransitionList = null;

        public Approach(String name, List<ProcedureWaypoint> waypointList,
                List<ApproachTransition> approachTransitionList) {
            Objects.requireNonNull(name, "name can't be null");
            Objects.requireNonNull(waypointList, "waypointList can't be null");

            this.name = name;
            this.waypointList = waypointList;
            if (approachTransitionList != null && !approachTransitionList.isEmpty())
                this.approachTransitionList = approachTransitionList;
        }

        public static class ApproachTransition {

            private final String name;
            private final List<ProcedureWaypoint> waypointList;

            public ApproachTransition(String name, List<ProcedureWaypoint> waypointList) {
                Objects.requireNonNull(name, "name can't be null");
                Objects.requireNonNull(waypointList, "waypointList can't be null");

                this.name = name;
                this.waypointList = waypointList;
            }

            public String getName() {
                return name;
            }

            public List<ProcedureWaypoint> getWaypointList() {
                return waypointList;
            }

        }

        public String getName() {
            return name;
        }

        public List<ProcedureWaypoint> getWaypointList() {
            return waypointList;
        }

        public List<ApproachTransition> getApproachTransitionList() {
            return approachTransitionList == null ? List.of() : approachTransitionList;
        }

    }

    public static class RunwayTransition {

        private final String runway;
        private final List<ProcedureWaypoint> waypointList;

        public RunwayTransition(String runway, List<ProcedureWaypoint> waypointList) {
            Objects.requireNonNull(runway, "runway can't be null");
            Objects.requireNonNull(waypointList, "waypointList can't be null");

            this.runway = runway;
            this.waypointList = waypointList;
        }

        public String getRunway() {
            return runway;
        }

        public List<ProcedureWaypoint> getWaypointList() {
            return waypointList;
        }

    }

    public static class ProcedureWaypoint implements MapPoint {

        private String sequentialId = null;
        private String name = null;
        private Type type = null;
        private Coordinates coordinates = null;
        private Integer speed = null;
        private Integer altitude = null;
        private Integer altitudeConsuetude = null;
        private AltitudeRestriction altitudeRestriction = null;
        private Flytype flytype = null;
        private HeadingCourse headingCourse = null;
        private Integer headingCourseValue = null;
        private Integer radialToIntercept = null;
        private Double dmeToIntercept = null;
        private SpecialTurn specialTurn = null;
        private HldRadOrInbd hldRadOrInbd = null;
        private Integer hldRadValue = null;
        private HldTurn hldTurn = null;
        private HldTimeOrDist hldTimeOrDist = null;
        private Double hldTdValue = null;
        private MapPointType pointType = null;

        public ProcedureWaypoint(String sequentialId, String name, Type type, Coordinates coordinates, Integer speed,
                Integer altitude, Integer altitudeConsuetude, AltitudeRestriction altitudeRestriction, Flytype flytype,
                HeadingCourse headingCourse, Integer headingCourseValue, Integer radialToIntercept,
                Double dmeToIntercept, SpecialTurn specialTurn, HldRadOrInbd hldRadOrInbd, Integer hldRadValue,
                HldTurn hldTurn, HldTimeOrDist hldTimeOrDist, Double hldTdValue, MapPointType pointType) {
            Objects.requireNonNull(sequentialId, "sequentialId can't be null");
            Objects.requireNonNull(name, "name can't be null");
            Objects.requireNonNull(type, "type can't be null");
            Objects.requireNonNull(coordinates, "coordinates can't be null");
            Objects.requireNonNull(speed, "speed can't be null");
            Objects.requireNonNull(altitude, "altitude can't be null");
            Objects.requireNonNull(altitudeConsuetude, "altitudeConsuetude can't be null");
            Objects.requireNonNull(altitudeRestriction, "altitudeRestriction can't be null");
            Objects.requireNonNull(pointType, "pointType can't be null");

            this.sequentialId = sequentialId;
            this.name = name;
            this.type = type;
            this.coordinates = coordinates;
            this.speed = speed;
            this.altitude = altitude;
            this.altitudeConsuetude = altitudeConsuetude;
            this.altitudeRestriction = altitudeRestriction;
            this.flytype = flytype;
            this.headingCourse = headingCourse;
            this.headingCourseValue = headingCourseValue;
            this.radialToIntercept = radialToIntercept;
            this.dmeToIntercept = dmeToIntercept;
            this.specialTurn = specialTurn;
            this.hldRadOrInbd = hldRadOrInbd;
            this.hldRadValue = hldRadValue;
            this.hldTurn = hldTurn;
            this.hldTimeOrDist = hldTimeOrDist;
            this.hldTdValue = hldTdValue;
            this.pointType = pointType;
        }

        @Override
        public String getId() {
            return name;
        }

        public String getSequentialId() {
            return sequentialId;
        }

        public String getName() {
            return name;
        }

        public Type getType() {
            return type;
        }

        @Override
        public Coordinates getCoordinates() {
            return coordinates;
        }

        public Integer getSpeed() {
            return speed;
        }

        public Integer getAltitude() {
            return altitude;
        }

        public Integer getAltitudeConsuetude() {
            return altitudeConsuetude;
        }

        public AltitudeRestriction getAltitudeRestriction() {
            return altitudeRestriction;
        }

        public Flytype getFlytype() {
            return flytype;
        }

        public HeadingCourse getHeadingCourse() {
            return headingCourse;
        }

        public Integer getHeadingCourseValue() {
            return headingCourseValue;
        }

        public Integer getRadialToIntercept() {
            return radialToIntercept;
        }

        public Double getDmeToIntercept() {
            return dmeToIntercept;
        }

        public SpecialTurn getSpecialTurn() {
            return specialTurn;
        }

        public HldRadOrInbd getHldRadOrInbd() {
            return hldRadOrInbd;
        }

        public Integer getHldRadValue() {
            return hldRadValue;
        }

        public HldTurn getHldTurn() {
            return hldTurn;
        }

        public HldTimeOrDist getHldTimeOrDist() {
            return hldTimeOrDist;
        }

        public Double getHldTdValue() {
            return hldTdValue;
        }

        @Override
        public MapPointType getMapPointType() {
            return pointType;
        }

        public static class WaypointBuilder {

            private String id = null;
            private String name = null;
            private Type type = null;
            private Coordinates coordinates = null;
            private Integer speed = null;
            private Integer altitude = null;
            private Integer altitudeConsuetude = null;
            private AltitudeRestriction altitudeRestriction = null;
            private Flytype flytype = null;
            private HeadingCourse headingCourse = null;
            private Integer headingCourseValue = null;
            private Integer radialToIntercept = null;
            private Double dmeToIntercept = null;
            private SpecialTurn specialTurn = null;
            private HldRadOrInbd hldRadOrInbd = null;
            private Integer hldRadValue = null;
            private HldTurn hldTurn = null;
            private HldTimeOrDist hldTimeOrDist = null;
            private Double hldTdValue = null;
            private MapPointType pointType = null;

            public WaypointBuilder setId(String id) {
                this.id = id;
                return this;
            }

            public WaypointBuilder setName(String name) {
                this.name = name;
                return this;
            }

            public WaypointBuilder setType(Type type) {
                this.type = type;
                return this;
            }

            public WaypointBuilder setType(String type) {
                Objects.requireNonNull(type, "type can't be null");

                if (type.isBlank())
                    throw new IllegalArgumentException("type can't be empty");

                switch (type) {
                    case "Normal":
                        this.type = Type.NORMAL;
                        break;
                    case "ConstHdgtoAlt":
                        this.type = Type.CONST_HDG_TO_ALT;
                        break;
                    case "Intc":
                        this.type = Type.INTERCEPT;
                        break;
                    case "VorRadialIntc":
                        this.type = Type.VOR_RADIAL_INTERCEPT;
                        break;
                    case "DmeIntc":
                        this.type = Type.DME_INTERCEPT;
                        break;
                    case "Vectors":
                        this.type = Type.VECTORS;
                        break;
                    case "PBD":
                        this.type = Type.POINT_BEARING_DISTANCE;
                        break;
                    case "Hold":
                        this.type = Type.HOLD;
                        break;
                    case "Runway":
                        this.type = Type.RUNWAY;
                        break;
                    default:
                        throw new IllegalArgumentException("type \"" + type + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setCoordinates(Coordinates coordinates) {
                this.coordinates = coordinates;
                return this;
            }

            public WaypointBuilder setCoordinates(String latitude, String longitude) {
                Objects.requireNonNull(latitude, "latitude can't be null");
                Objects.requireNonNull(longitude, "longitude can't be null");

                if (latitude.isBlank())
                    throw new IllegalArgumentException("latitude can't be empty");
                if (longitude.isBlank())
                    throw new IllegalArgumentException("longitude can't be empty");

                coordinates = new Coordinates(Double.parseDouble(latitude.trim()),
                        Double.parseDouble(longitude.trim()));

                return this;
            }

            public WaypointBuilder setSpeed(Integer speed) {
                this.speed = speed;
                return this;
            }

            public WaypointBuilder setSpeed(String speed) {
                Objects.requireNonNull(speed, "speed can't be null");

                if (speed.isBlank())
                    throw new IllegalArgumentException("speed can't be empty");

                this.speed = Integer.valueOf(speed.trim());

                return this;
            }

            public WaypointBuilder setAltitude(Integer altitude) {
                this.altitude = altitude;
                return this;
            }

            public WaypointBuilder setAltitude(String altitude) {
                Objects.requireNonNull(altitude, "altitude can't be null");

                if (altitude.isBlank())
                    throw new IllegalArgumentException("altitude can't be empty");

                this.altitude = Integer.valueOf(altitude.trim());

                return this;
            }

            public WaypointBuilder setAltitudeConsuetude(Integer altitudeConsuetude) {
                this.altitudeConsuetude = altitudeConsuetude;
                return this;
            }

            public WaypointBuilder setAltitudeConsuetude(String altitudeConsuetude) {
                Objects.requireNonNull(altitudeConsuetude, "altitudeConsuetude can't be null");

                if (altitudeConsuetude.isBlank())
                    throw new IllegalArgumentException("altitudeConsuetude can't be empty");

                this.altitudeConsuetude = Integer.valueOf(altitudeConsuetude.trim());

                return this;
            }

            public WaypointBuilder setAltitudeRestriction(AltitudeRestriction altitudeRestriction) {
                this.altitudeRestriction = altitudeRestriction;
                return this;
            }

            public WaypointBuilder setAltitudeRestriction(String altitudeRestriction) {
                Objects.requireNonNull(altitudeRestriction, "altitudeRestriction can't be null");

                if (altitudeRestriction.isBlank())
                    throw new IllegalArgumentException("altitudeRestriction can't be empty");

                switch (altitudeRestriction) {
                    case "at":
                        this.altitudeRestriction = AltitudeRestriction.AT;
                        break;
                    case "above":
                        this.altitudeRestriction = AltitudeRestriction.ABOVE;
                        break;
                    case "below":
                        this.altitudeRestriction = AltitudeRestriction.BELOW;
                        break;
                    default:
                        throw new IllegalArgumentException(
                                "altitudeRestriction \"" + altitudeRestriction + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setFlytype(Flytype flytype) {
                this.flytype = flytype;
                return this;
            }

            public WaypointBuilder setFlytype(String flytype) {
                if (flytype == null)
                    return this;

                switch (flytype) {
                    case "Fly-by":
                        this.flytype = Flytype.FLY_BY;
                        break;
                    case "Fly-over":
                        this.flytype = Flytype.FLY_OVER;
                        break;
                    default:
                        throw new IllegalArgumentException("flytype \"" + flytype + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHeadingCourse(HeadingCourse headingCourse) {
                this.headingCourse = headingCourse;
                return this;
            }

            public WaypointBuilder setHeadingCourse(String headingCourse) {
                if (headingCourse == null)
                    return this;

                switch (headingCourse.trim()) {
                    case "0":
                        this.headingCourse = HeadingCourse.OMITTED;
                        break;
                    case "1":
                        this.headingCourse = HeadingCourse.FIXED_BOW;
                        break;
                    default:
                        throw new IllegalArgumentException("headingCourse \"" + headingCourse + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHeadingCourseValue(Integer headingCourseValue) {
                this.headingCourseValue = headingCourseValue;
                return this;
            }

            public WaypointBuilder setHeadingCourseValue(String headingCourseValue) {
                if (headingCourseValue == null)
                    return this;

                this.headingCourseValue = Integer.valueOf(headingCourseValue.trim());

                return this;
            }

            public WaypointBuilder setRadialToIntercept(Integer radialToIntercept) {
                this.radialToIntercept = radialToIntercept;
                return this;
            }

            public WaypointBuilder setRadialToIntercept(String radialToIntercept) {
                if (radialToIntercept == null)
                    return this;

                this.radialToIntercept = Integer.valueOf(radialToIntercept.trim());

                return this;
            }

            public WaypointBuilder setDmeToIntercept(Double dmeToIntercept) {
                this.dmeToIntercept = dmeToIntercept;
                return this;
            }

            public WaypointBuilder setDmeToIntercept(String dmeToIntercept) {
                if (dmeToIntercept == null)
                    return this;

                this.dmeToIntercept = Double.valueOf(dmeToIntercept.trim());

                return this;
            }

            public WaypointBuilder setSpecialTurn(SpecialTurn specialTurn) {
                this.specialTurn = specialTurn;
                return this;
            }

            public WaypointBuilder setSpecialTurn(String specialTurn) {
                if (specialTurn == null)
                    return this;

                switch (specialTurn) {
                    case "Auto":
                        this.specialTurn = SpecialTurn.AUTO;
                        break;
                    case "Left":
                        this.specialTurn = SpecialTurn.LEFT;
                        break;
                    case "Right":
                        this.specialTurn = SpecialTurn.RIGHT;
                        break;
                    default:
                        throw new IllegalArgumentException("specialTurn \"" + specialTurn + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHldRadOrInbd(HldRadOrInbd hldRadOrInbd) {
                this.hldRadOrInbd = hldRadOrInbd;
                return this;
            }

            public WaypointBuilder setHdlRadOrInbd(String hldRadOrInbd) {
                if (hldRadOrInbd == null)
                    return this;

                switch (hldRadOrInbd) {
                    case "Inbd":
                        this.hldRadOrInbd = HldRadOrInbd.INBD;
                        break;
                    case "Rad":
                        this.hldRadOrInbd = HldRadOrInbd.RAD;
                        break;
                    default:
                        throw new IllegalArgumentException("hldRadOrInbd \"" + hldRadOrInbd + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHldRadValue(Integer hldRadValue) {
                this.hldRadValue = hldRadValue;
                return this;
            }

            public WaypointBuilder setHldRadValue(String hldRadValue) {
                if (hldRadValue == null)
                    return this;

                this.hldRadValue = Integer.valueOf(hldRadValue.trim());

                return this;
            }

            public WaypointBuilder setHldTurn(HldTurn hldTurn) {
                this.hldTurn = hldTurn;
                return this;
            }

            public WaypointBuilder setHldTurn(String hldTurn) {
                if (hldTurn == null)
                    return this;

                switch (hldTurn) {
                    case "Left":
                        this.hldTurn = HldTurn.LEFT;
                        break;
                    case "Right":
                        this.hldTurn = HldTurn.RIGHT;
                        break;
                    default:
                        throw new IllegalArgumentException("hldTurn \"" + hldTurn + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHldTimeOrDist(HldTimeOrDist hldTimeOrDist) {
                this.hldTimeOrDist = hldTimeOrDist;
                return this;
            }

            public WaypointBuilder setHldTimeOrDist(String hldTimeOrDist) {
                if (hldTimeOrDist == null)
                    return this;

                switch (hldTimeOrDist) {
                    case "Dist":
                        this.hldTimeOrDist = HldTimeOrDist.DIST;
                        break;
                    case "Time":
                        this.hldTimeOrDist = HldTimeOrDist.TIME;
                        break;
                    default:
                        throw new IllegalArgumentException("hldTimeOrDist \"" + hldTimeOrDist + "\" isn't valid");
                }

                return this;
            }

            public WaypointBuilder setHldTdValue(Double hldTsValue) {
                this.hldTdValue = hldTsValue;
                return this;
            }

            public WaypointBuilder setHldTdValue(String hldTdValue) {
                if (hldTdValue == null)
                    return this;

                this.hldTdValue = Double.valueOf(hldTdValue.trim());

                return this;
            }

            public WaypointBuilder setPointType(MapPointType pointType) {
                Objects.requireNonNull(pointType, "pointType can't be null");

                this.pointType = pointType;

                return this;
            }

            public ProcedureWaypoint build() {
                return new ProcedureWaypoint(id, name, type, coordinates, speed, altitude, altitudeConsuetude,
                        altitudeRestriction, flytype, headingCourse, headingCourseValue, radialToIntercept,
                        dmeToIntercept, specialTurn, hldRadOrInbd, hldRadValue, hldTurn, hldTimeOrDist, hldTdValue,
                        pointType);
            }

        }

        public enum Type {
            NORMAL,
            CONST_HDG_TO_ALT,
            INTERCEPT,
            VOR_RADIAL_INTERCEPT,
            DME_INTERCEPT,
            VECTORS,
            POINT_BEARING_DISTANCE,
            HOLD,
            RUNWAY;
        }

        public enum AltitudeRestriction {
            ABOVE,
            AT,
            BELOW;
        }

        public enum Flytype {
            FLY_BY,
            FLY_OVER;
        }

        public enum HeadingCourse {
            OMITTED,
            FIXED_BOW;
        }

        public enum SpecialTurn {
            AUTO,
            LEFT,
            RIGHT;
        }

        public enum HldRadOrInbd {
            INBD,
            RAD;
        }

        public enum HldTurn {
            LEFT,
            RIGHT;
        }

        public enum HldTimeOrDist {
            DIST,
            TIME;
        }

    }

}
