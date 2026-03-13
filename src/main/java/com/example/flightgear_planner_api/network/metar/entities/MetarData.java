package com.example.flightgear_planner_api.network.metar.entities;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.example.flightgear_planner_api.network.metar.enums.Coverage;
import com.example.flightgear_planner_api.network.metar.enums.MetarType;

public class MetarData {

    // ICAO identifier [Default: ""]
    private String icaoId;

    // The time the observation was received (yyyy-mm-dd hh:mm:ss.sssZ) [Default:
    // ""]
    private String receiptTime;

    // The observation time (UNIX timestamp)
    private Integer obsTime;

    // The time of the report (yyyy-mm-dd hh:mm:ss.sssZ) [Default: ""]
    private String reportTime;

    // Temperature in Celsius [Default: 0]
    private Number temp;

    // Dewpoint temperature in Celsius [Default: null]
    private Number dewp;

    // Wind direction in degrees or VRB for variable winds (integer | string)
    // [Default: null]
    private String wdir; // >=0

    // Wind speed in knot [Default: null]
    private Integer wspd; // >=0

    // Wind gusts in knots [Default: null]
    private Integer wgst; // >=0

    // Visibility in statute miles, 10+ is greater than 10 sm (number | string)
    // [Default: null]
    private String visib;

    // Altimeter setting in hectopascals [Default: null]
    private Number altim;

    // Sea level pressure in hectopascals [Default: null]
    private Number slp;

    // Encoded present weather string [Default: null]
    private String wxString;

    // Pressure tendency over last 3 hours in hectopascals [Default: null]
    private Number presTend;

    // Maximum temperature over last 6 hours in Celsius [Default: null]
    private Number maxT;

    // Minimum temperature over last 6 hours in Celsius [Default: null]
    private Number minT;

    // Maximum temperature over last 24 hours in Celsius [Default: null]
    private Number maxT24;

    // Minimum temperature over last 24 hours in Celsius [Default: null]
    private Number minT24;

    // Precipitation over last hour in inches [Default: null]
    private Number precip; // >=0

    // Precipitation over last 3 hours in inches [Default: null]
    private Number pcp3hr; // >=0

    // Precipitation over last 6 hours in inches [Default: null]
    private Number pcp6hr; // >=0

    // Precipitation over last 24 hours in inches [Default: null]
    private Number pcp24hr; // >=0

    // Snow depth in inches [Default: null]
    private Number snow; // >=0

    // Vertical visibility in feet [Default: null]
    private Integer vertVis; // >=0

    // Type of encoding [Allowed values: METAR, SPECI, SYNOP, BUOY, CMAN] [Default:
    // null]
    private String metarType;

    // Raw text of observation [Default: null]
    private String rawOb;

    // Latitude of site in degrees [Default: 0]
    private Number lat;

    // Longitude of site in degrees [Default: 0]
    private Number lon;

    // Elevation of site in meters [Default: 0]
    private Integer elev;

    // Full name of the site [Default: ""]
    private String name;

    // // Cover coverage [Allowed values: CLR, CAVOK, FEW, SCT, BKN, OVC, OVX]
    private String cover;

    // Clouds [Default: []]
    private CloudLayer[] clouds;

    // Flight category restriction [Default: ""]
    private String fltCat;

    public Optional<String> getIcaoId() {
        return (icaoId == null || icaoId.isEmpty()) ? Optional.empty() : Optional.of(icaoId);
    }

    public Optional<OffsetDateTime> getReceiptTime() {
        if (receiptTime == null || receiptTime.isEmpty())
            return Optional.empty();

        OffsetDateTime date = OffsetDateTime.parse(receiptTime);

        return Optional.of(date);
    }

    public Optional<Integer> getObservationTime() {
        return obsTime == null ? Optional.empty() : Optional.of(obsTime);
    }

    public Optional<OffsetDateTime> getReportTime() {
        if (reportTime == null || reportTime.isEmpty())
            return Optional.empty();

        OffsetDateTime date = OffsetDateTime.parse(reportTime);

        return Optional.of(date);
    }

    public Optional<Integer> getTemperature() {
        return temp == null ? Optional.empty() : Optional.of(temp.intValue());
    }

    public Optional<Integer> getDewpoint() {
        return dewp == null ? Optional.empty() : Optional.of(dewp.intValue());
    }

    public Optional<String> getWindDirection() {
        return (wdir == null || wdir.isEmpty()) ? Optional.empty() : Optional.of(wdir);
    }

    public Optional<Integer> getWindSpeed() {
        return wspd == null ? Optional.empty() : Optional.of(wspd);
    }

    public Optional<Integer> getWindGusts() {
        return wgst == null ? Optional.empty() : Optional.of(wgst);
    }

    public Optional<String> getVisibility() {
        return (visib == null || visib.isEmpty()) ? Optional.empty() : Optional.of(visib);
    }

    public Optional<Integer> getAltimeter() {
        return altim == null ? Optional.empty() : Optional.of(altim.intValue());
    }

    public Optional<Integer> getSeaLevelPressure() {
        return slp == null ? Optional.empty() : Optional.of(slp.intValue());
    }

    public Optional<String> getWeatherString() {
        return (wxString == null || wxString.isEmpty()) ? Optional.empty() : Optional.of(wxString);
    }

    public Optional<Integer> getPressureTendency() {
        return presTend == null ? Optional.empty() : Optional.of(presTend.intValue());
    }

    public Optional<Integer> getMaximumTemp6h() {
        return maxT == null ? Optional.empty() : Optional.of(maxT.intValue());
    }

    public Optional<Integer> getMinimumTemp6h() {
        return minT == null ? Optional.empty() : Optional.of(minT.intValue());
    }

    public Optional<Integer> getMaximumTemp24h() {
        return maxT24 == null ? Optional.empty() : Optional.of(maxT24.intValue());
    }

    public Optional<Integer> getMinimumTemp24h() {
        return minT24 == null ? Optional.empty() : Optional.of(minT24.intValue());
    }

    public Optional<Integer> getPrecipitation3h() {
        return pcp3hr == null ? Optional.empty() : Optional.of(pcp3hr.intValue());
    }

    public Optional<Integer> getPrecipitation6h() {
        return pcp6hr == null ? Optional.empty() : Optional.of(pcp6hr.intValue());
    }

    public Optional<Integer> getPrecipitation24h() {
        return pcp24hr == null ? Optional.empty() : Optional.of(pcp24hr.intValue());
    }

    public Optional<Integer> getSnow() {
        return snow == null ? Optional.empty() : Optional.of(snow.intValue());
    }

    public Optional<Integer> getVerticalVisibility() {
        return vertVis == null ? Optional.empty() : Optional.of(vertVis);
    }

    public Optional<MetarType> getMetarType() {
        return (metarType == null || metarType.isEmpty()) ? Optional.empty()
                : Optional.of(MetarType.valueOf(metarType));
    }

    public Optional<String> getRawObservation() {
        return (rawOb == null || rawOb.isEmpty()) ? Optional.empty() : Optional.of(rawOb);
    }

    public Double getLatitude() {
        return lat.doubleValue();
    }

    public Double getLongitude() {
        return lon.doubleValue();
    }

    public Integer getElevation() {
        return elev;
    }

    public Optional<Coverage> getCoverage() {
        return (cover == null || cover.isEmpty()) ? Optional.empty() : Optional.of(Coverage.valueOf(cover));
    }

    public List<CloudLayer> getCloudLayerList() {
        return (clouds == null || clouds.length == 0) ? List.of() : List.of(clouds);
    }

    public Optional<String> getCategoryRestriction() {
        return (fltCat == null || fltCat.isEmpty()) ? Optional.empty() : Optional.of(fltCat);
    }

    public String getMetarReport() {
        StringBuilder builder = new StringBuilder();

        getIcaoId().ifPresent(icao -> builder.append("Icao: ").append(icao).append("\n"));
        getReceiptTime().ifPresent(time -> builder.append("Rec. time: ").append(time.toString()).append("\n"));
        getObservationTime().ifPresent(time -> builder.append("Obs. time: ").append(time).append("\n"));
        getReportTime().ifPresent(time -> builder.append("Rep. time: ").append(time.toString()).append("\n"));
        getTemperature().ifPresent(temp -> builder.append("Temp: ").append(temp).append(" °C\n"));
        getDewpoint().ifPresent(dew -> builder.append("Dew point: ").append(dew).append(" °C\n"));
        getWindDirection().ifPresent(dir -> builder.append("Wind dir.: ").append(dir).append("\n"));
        getWindSpeed().ifPresent(speed -> builder.append("Wind speed: ").append(speed).append(" kts\n"));
        getWindGusts().ifPresent(gusts -> builder.append("Wind gusts: ").append(gusts).append(" kts\n"));
        getVisibility().ifPresent(vis -> builder.append("Visibility: ").append(vis).append("miles\n"));
        getAltimeter().ifPresent(alt -> builder.append("Altimeter: ").append(alt).append(" hPa\n"));
        getSeaLevelPressure().ifPresent(press -> builder.append("Sea press.: ").append(press).append(" hPa\n"));
        getWeatherString().ifPresent(str -> builder.append("Weather str.: ").append(str).append("\n"));
        getPressureTendency().ifPresent(press -> builder.append("Press. tendency: ").append(press).append(" hPa\n"));
        getMaximumTemp6h().ifPresent(temp -> builder.append("6h max temp.: ").append(temp).append(" °C\n"));
        getMinimumTemp6h().ifPresent(temp -> builder.append("6h min temp.: ").append(temp).append(" °C\n"));
        getMaximumTemp24h().ifPresent(temp -> builder.append("24h max temp.: ").append(temp).append(" °C\n"));
        getMinimumTemp24h().ifPresent(temp -> builder.append("24h min temp.: ").append(temp).append(" °C\n"));
        getPrecipitation3h().ifPresent(prec -> builder.append("3h prec.: ").append(prec).append(" in\n"));
        getPrecipitation6h().ifPresent(prec -> builder.append("6h prec.: ").append(prec).append(" in\n"));
        getPrecipitation24h().ifPresent(prec -> builder.append("24h prec.: ").append(prec).append(" in\n"));
        getSnow().ifPresent(s -> builder.append("Snow: ").append(s).append(" in\n"));
        getVerticalVisibility().ifPresent(vVis -> builder.append("Vert. vis.: ").append(vVis).append(" ft\n"));
        getMetarType().ifPresent(type -> builder.append("Metar type: ").append(type.toString()).append("\n"));
        getRawObservation().ifPresent(obs -> builder.append("Raw obs.: ").append(obs).append("\n"));
        builder.append("Coords: ").append(getLatitude()).append(" - ").append(getLongitude()).append("\n");
        builder.append("Elevation: ").append(getElevation()).append("m\n");
        getCoverage().ifPresent(cov -> builder.append("Coverage: ").append(cov).append("\n"));
        if (!getCloudLayerList().isEmpty()) {
            builder.append("Cloud layers:\n");
            getCloudLayerList().forEach(layer -> builder.append(layer.getLayerReport()).append("\n"));
        }
        getCategoryRestriction().ifPresent(res -> builder.append("Cat. res.: ").append(res).append("\n"));

        return builder.toString().stripTrailing();
    }

    @Override
    public String toString() {
        return "MetarData [icaoId=" + icaoId + ", receiptTime=" + receiptTime + ", obsTime=" + obsTime + ", reportTime="
                + reportTime + ", temp=" + temp + ", dewp=" + dewp + ", wdir=" + wdir + ", wspd=" + wspd + ", wgst="
                + wgst + ", visib=" + visib + ", altim=" + altim + ", slp=" + slp + ", wxString=" + wxString
                + ", presTend=" + presTend + ", maxT=" + maxT + ", minT=" + minT + ", maxT24=" + maxT24 + ", minT24="
                + minT24 + ", precip=" + precip + ", pcp3hr=" + pcp3hr + ", pcp6hr=" + pcp6hr + ", pcp24hr=" + pcp24hr
                + ", snow=" + snow + ", vertVis=" + vertVis + ", metarType=" + metarType + ", rawOb=" + rawOb + ", lat="
                + lat + ", lon=" + lon + ", elev=" + elev + ", name=" + name + ", cover=" + cover + ", clouds="
                + Arrays.toString(clouds) + ", fltCat=" + fltCat + "]";
    }

}
