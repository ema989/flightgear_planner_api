package com.example.flightgear_planner_api.air_data.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.nio.charset.Charset;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.springframework.stereotype.Repository;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import com.example.flightgear_planner_api.air_data.entities.AirwaySegment;
import com.example.flightgear_planner_api.air_data.entities.AirwaySegment.AirwaySegmentType;
import com.example.flightgear_planner_api.air_data.entities.Coordinates;
import com.example.flightgear_planner_api.air_data.entities.Dme;
import com.example.flightgear_planner_api.air_data.entities.Dme.DmeType;
import com.example.flightgear_planner_api.air_data.entities.DmeIls;
import com.example.flightgear_planner_api.air_data.entities.Fix;
import com.example.flightgear_planner_api.air_data.entities.Glideslope;
import com.example.flightgear_planner_api.air_data.entities.Helipad;
import com.example.flightgear_planner_api.air_data.entities.LandRunway;
import com.example.flightgear_planner_api.air_data.entities.Localizer;
import com.example.flightgear_planner_api.air_data.entities.MarkerBeacon;
import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.NavAid.NavAidType;
import com.example.flightgear_planner_api.air_data.entities.Ndb;
import com.example.flightgear_planner_api.air_data.entities.NdbDme;
import com.example.flightgear_planner_api.air_data.entities.Port;
import com.example.flightgear_planner_api.air_data.entities.Port.PortType;
import com.example.flightgear_planner_api.air_data.entities.Procedure;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Approach.ApproachTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint.WaypointBuilder;
import com.example.flightgear_planner_api.air_data.entities.Procedure.RunwayTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Sid.SidTransition;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star;
import com.example.flightgear_planner_api.air_data.entities.Procedure.Star.StarTransition;
import com.example.flightgear_planner_api.air_data.entities.RadioStation;
import com.example.flightgear_planner_api.air_data.entities.Vor;
import com.example.flightgear_planner_api.air_data.entities.VorDme;
import com.example.flightgear_planner_api.air_data.entities.VorTac;
import com.example.flightgear_planner_api.air_data.entities.WaterRunway;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.DataLoader;
import com.example.flightgear_planner_api.utilities.EarthMath;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

//TODO: add controls with exception for invalid lines.

@Repository
public class LocalDataLoader implements DataLoader {

    private static final String APT_FILE = "flight_data/apt.dat";
    private static final String NAV_FILE = "flight_data/nav.dat";
    private static final String FIX_FILE = "flight_data/fix.dat";
    private static final String AWY_FILE = "flight_data/awy.dat";
    private static final String PROCEDURE_FOLDER = "flight_data/procedures";
    private static final String ICAO_MACRO_AREAS_FILE = "flight_data/icao_macro_areas.json";
    private static final String ICAO_COUNTRY_PREFIX_FILE = "flight_data/icao_country_prefixes.json";

    /*****************
     * PORTS SECTION *
     *****************/

    private ConcurrentLinkedQueue<Integer> portIndexQueue;

    @SuppressWarnings("CallToPrintStackTrace")
    private void createPortIndexQueue() {
        List<Integer> indexList = new ArrayList<>();
        String currentLine;

        try (LineNumberReader reader = new LineNumberReader(
                new InputStreamReader(new FileInputStream(APT_FILE), "UTF-8"))) {
            while ((currentLine = reader.readLine()) != null) {
                if (currentLine.matches("^1\\s+.*")) {
                    indexList.add(reader.getLineNumber() - 1);
                    continue;
                }
                if (currentLine.matches("^16\\s+.*")) {
                    indexList.add(reader.getLineNumber() - 1);
                    continue;
                }
                if (currentLine.matches("^17\\s+.*"))
                    indexList.add(reader.getLineNumber() - 1);
            }
            reader.close();
            portIndexQueue = new ConcurrentLinkedQueue<>(indexList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public CompletableFuture<Map<String, Port>> loadPortMap() {
        createPortIndexQueue();

        return CompletableFuture.supplyAsync(() -> {
            Map<String, Port> portMap = new HashMap<>();

            @SuppressWarnings("CallToPrintStackTrace")
            Runnable work = () -> {
                try (LineNumberReader reader = new LineNumberReader(
                        new InputStreamReader(new FileInputStream(APT_FILE), "UTF-8"))) {
                    int currentIndex = 0;
                    String currentLine = null;

                    Integer portToWork;

                    while (true) {
                        portToWork = portIndexQueue.poll();
                        if (portToWork == null)
                            break;

                        while (currentIndex != portToWork) {
                            currentIndex = reader.getLineNumber();
                            currentLine = reader.readLine();
                        }

                        if (currentLine != null && currentLine.matches("^1\\s+.*")) {
                            elaborateAirport(currentLine, reader, portMap);
                            continue;
                        }
                        if (currentLine != null && currentLine.matches("^16\\s+.*")) {
                            elaborateSeaport(currentLine, reader, portMap);
                            continue;
                        }
                        if (currentLine != null && currentLine.matches("^17\\s+.*"))
                            elaborateHeliport(currentLine, reader, portMap);
                    }

                    reader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            };

            int proc = Runtime.getRuntime().availableProcessors();
            List<CompletableFuture<Void>> workers = new ArrayList<>(proc);
            for (int i = 0; i < proc; i++) {
                workers.add(CompletableFuture.runAsync(work));
            }
            CompletableFuture.allOf(workers.toArray(CompletableFuture[]::new)).join();

            return Map.copyOf(portMap);
        });
    }

    private void elaborateAirport(String firstLine, LineNumberReader reader, Map<String, Port> portMap)
            throws IOException {
        // Common variables

        String currentLine;
        String[] splitted = firstLine.split("\\s+");

        // Airport varibles

        String icao;
        String name;
        int elevation;
        List<LandRunway> landRnwList = new ArrayList<>(5);
        List<Helipad> helipadList = new ArrayList<>(5);
        List<WaterRunway> waterRnwList = new ArrayList<>(5);
        List<RadioStation> radioList = new ArrayList<>(5);

        icao = splitted[4];
        name = splitted[5];
        if (splitted.length > 6) {
            for (int i = 6; i < splitted.length; i++)
                name = name.concat(" " + splitted[i]);
        }
        elevation = Integer.parseInt(splitted[1]);

        // Runway/Helipad variables

        String designation_1;
        Coordinates coordinates_1;

        String designation_2;
        Coordinates coordinates_2;

        int buoys;
        boolean perimeterBuoys;

        // Location variables

        Coordinates towerCoordinates = null;

        // Radio station variables

        String denomination;

        while ((currentLine = reader.readLine()) != null && !currentLine.matches("^\\s*$")) {
            if (currentLine.matches("100\\s+.*")) {
                splitted = currentLine.split("\\s+");
                designation_1 = splitted[8];
                coordinates_1 = new Coordinates(Double.parseDouble(splitted[9]), Double.parseDouble(splitted[10]));
                designation_2 = splitted[17];
                coordinates_2 = new Coordinates(Double.parseDouble(splitted[18]), Double.parseDouble(splitted[19]));
                landRnwList.add(new LandRunway(designation_1, coordinates_1, coordinates_2));
                landRnwList.add(new LandRunway(designation_2, coordinates_2, coordinates_1));
                continue;
            }
            if (currentLine.matches("^101\\s+.*")) {
                splitted = currentLine.split("\\s+");
                buoys = Integer.parseInt(splitted[2]);
                perimeterBuoys = buoys != 0;

                if (splitted.length == 8) {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[6]), Double.parseDouble(splitted[7]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2, perimeterBuoys));
                } else {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    designation_2 = splitted[6];
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[7]), Double.parseDouble(splitted[8]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2,
                            perimeterBuoys));
                    waterRnwList.add(new WaterRunway(designation_2, coordinates_2, coordinates_1,
                            perimeterBuoys));
                }
                continue;
            }
            if (currentLine.matches("^102\\s+.*")) {
                splitted = currentLine.split("\\s+");
                designation_1 = splitted[1];
                coordinates_1 = new Coordinates(Double.parseDouble(splitted[2]), Double.parseDouble(splitted[3]));
                helipadList.add(new Helipad(designation_1, coordinates_1, Double.parseDouble(splitted[4])));
                continue;
            }
            if (currentLine.matches("^14\\s+.*")) {
                splitted = currentLine.split("\\s+");
                towerCoordinates = new Coordinates(Double.parseDouble(splitted[1]), Double.parseDouble(splitted[2]));
                continue;
            }
            if (currentLine.matches("^50\\s+.*") ||
                    currentLine.matches("^51\\s+.*") ||
                    currentLine.matches("^52\\s+.*") ||
                    currentLine.matches("^53\\s+.*") ||
                    currentLine.matches("^54\\s+.*") ||
                    currentLine.matches("^55\\s+.*") ||
                    currentLine.matches("^56\\s+.*")) {
                splitted = currentLine.split("\\s+");
                denomination = splitted[2];
                for (int i = 3; i < splitted.length; i++) {
                    if (i == (splitted.length - 1))
                        denomination = denomination.concat(splitted[i]);
                    else
                        denomination = denomination.concat(splitted[i] + " ");
                }
                radioList.add(new RadioStation(denomination, splitted[1]));
            }
        }

        if (towerCoordinates == null) {
            List<Coordinates> coordList = new ArrayList<>();
            if (!landRnwList.isEmpty())
                landRnwList.forEach(runway -> coordList.add(runway.getStartCoordinates()));
            if (!helipadList.isEmpty())
                helipadList.forEach(helipad -> coordList.add(helipad.getCoordinates()));
            if (!waterRnwList.isEmpty())
                waterRnwList.forEach(runway -> coordList.add(runway.getStartCoordinates()));
            towerCoordinates = EarthMath.calculateCentre(coordList);
        }

        landRnwList = List.copyOf(landRnwList);
        helipadList = List.copyOf(helipadList);
        waterRnwList = List.copyOf(waterRnwList);

        Port airport = new Port(icao, name, elevation, towerCoordinates, PortType.AIRPORT, landRnwList, helipadList,
                waterRnwList, radioList);
        synchronized (portMap) {
            portMap.put(icao, airport);
        }
    }

    private void elaborateSeaport(String firstLine, LineNumberReader reader, Map<String, Port> portMap)
            throws IOException {
        // Common variables

        String currentLine;
        String[] splitted = firstLine.split("\\s+");

        // Seaport variables

        String icao;
        String name;
        int elevation;
        List<WaterRunway> waterRnwList = new ArrayList<>(5);
        List<RadioStation> radioList = new ArrayList<>(5);

        icao = splitted[4];
        name = splitted[5];
        if (splitted.length > 6) {
            for (int i = 6; i < splitted.length; i++)
                name = name.concat(" " + splitted[i]);
        }
        elevation = Integer.parseInt(splitted[1]);

        // Runway variables

        String designation_1;
        Coordinates coordinates_1;

        String designation_2;
        Coordinates coordinates_2;

        int buoys;
        boolean perimeterBuoys;

        // Location variables

        Coordinates towerCoordinates = null;

        // Radio station variables

        String denomination;

        while ((currentLine = reader.readLine()) != null && !currentLine.matches("^\\s*$")) {
            if (currentLine.matches("^101\\s+.*")) {
                splitted = currentLine.split("\\s+");

                buoys = Integer.parseInt(splitted[2]);
                perimeterBuoys = buoys != 0;

                if (splitted.length == 8) {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[6]), Double.parseDouble(splitted[7]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2,
                            perimeterBuoys));
                } else {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    designation_2 = splitted[6];
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[7]), Double.parseDouble(splitted[8]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2,
                            perimeterBuoys));
                    waterRnwList.add(new WaterRunway(designation_2, coordinates_2, coordinates_1,
                            perimeterBuoys));
                }
                continue;
            }
            if (currentLine.matches("^14\\s+.*")) {
                splitted = currentLine.split("\\s+");
                towerCoordinates = new Coordinates(Double.parseDouble(splitted[1]), Double.parseDouble(splitted[2]));
                continue;
            }
            if (currentLine.matches("^50\\s+.*") ||
                    currentLine.matches("^51\\s+.*") ||
                    currentLine.matches("^52\\s+.*") ||
                    currentLine.matches("^53\\s+.*") ||
                    currentLine.matches("^54\\s+.*") ||
                    currentLine.matches("^55\\s+.*") ||
                    currentLine.matches("^56\\s+.*")) {
                splitted = currentLine.split("\\s+");
                denomination = splitted[2];
                for (int i = 3; i < splitted.length; i++) {
                    if (i == (splitted.length - 1))
                        denomination = denomination.concat(splitted[i]);
                    else
                        denomination = denomination.concat(splitted[i] + " ");
                }
                radioList.add(new RadioStation(denomination, splitted[1]));
            }
        }

        if (towerCoordinates == null) {
            List<Coordinates> coordList = new ArrayList<>();
            if (!waterRnwList.isEmpty())
                waterRnwList.forEach(runway -> coordList.add(runway.getStartCoordinates()));
            towerCoordinates = EarthMath.calculateCentre(coordList);
        }

        waterRnwList = List.copyOf(waterRnwList);
        radioList = List.copyOf(radioList);

        Port seaport = new Port(icao, name, elevation, towerCoordinates, PortType.SEAPORT, List.of(), List.of(),
                waterRnwList, radioList);
        synchronized (portMap) {
            portMap.put(icao, seaport);
        }
    }

    private void elaborateHeliport(String firstLine, LineNumberReader reader, Map<String, Port> portMap)
            throws IOException {
        // Common variables

        String currentLine;
        String[] splitted = firstLine.split("\\s+");

        // Airport varibles

        String icao;
        String name;
        int elevation;
        List<LandRunway> landRnwList = new ArrayList<>(5);
        List<Helipad> helipadList = new ArrayList<>(5);
        List<WaterRunway> waterRnwList = new ArrayList<>(5);
        List<RadioStation> radioList = new ArrayList<>(5);

        icao = splitted[4];
        name = splitted[5];
        if (splitted.length > 6) {
            for (int i = 6; i < splitted.length; i++)
                name = name.concat(" " + splitted[i]);
        }
        elevation = Integer.parseInt(splitted[1]);

        // Runway/Helipad variables

        String designation_1;
        Coordinates coordinates_1;

        String designation_2;
        Coordinates coordinates_2;

        int buoys;
        boolean perimeterBuoys;

        double trueHeading;

        // Location variables

        Coordinates towerCoordinates = null;

        // Radio station variables

        String denomination;

        while ((currentLine = reader.readLine()) != null && !currentLine.matches("^\\s*$")) {
            if (currentLine.matches("^100\\s+.*")) {
                splitted = currentLine.split("\\s+");

                designation_1 = splitted[8];
                coordinates_1 = new Coordinates(Double.parseDouble(splitted[9]), Double.parseDouble(splitted[10]));

                designation_2 = splitted[17];
                coordinates_2 = new Coordinates(Double.parseDouble(splitted[18]), Double.parseDouble(splitted[19]));

                landRnwList.add(new LandRunway(designation_1, coordinates_1, coordinates_2));
                landRnwList.add(new LandRunway(designation_2, coordinates_2, coordinates_1));
                continue;
            }
            if (currentLine.matches("^101\\s+.*")) {
                splitted = currentLine.split("\\s+");

                buoys = Integer.parseInt(splitted[2]);
                perimeterBuoys = buoys != 0;

                if (splitted.length == 8) {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[6]), Double.parseDouble(splitted[7]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2,
                            perimeterBuoys));
                } else {
                    designation_1 = splitted[3];
                    coordinates_1 = new Coordinates(Double.parseDouble(splitted[4]), Double.parseDouble(splitted[5]));
                    designation_2 = splitted[6];
                    coordinates_2 = new Coordinates(Double.parseDouble(splitted[7]), Double.parseDouble(splitted[8]));
                    waterRnwList.add(new WaterRunway(designation_1, coordinates_1, coordinates_2,
                            perimeterBuoys));
                    waterRnwList.add(new WaterRunway(designation_2, coordinates_2, coordinates_1,
                            perimeterBuoys));
                }
                continue;
            }
            if (currentLine.matches("^102\\s+.*")) {
                splitted = currentLine.split("\\s+");
                designation_1 = splitted[1];
                coordinates_1 = new Coordinates(Double.parseDouble(splitted[2]), Double.parseDouble(splitted[3]));
                trueHeading = Double.parseDouble(splitted[4]);
                helipadList.add(new Helipad(designation_1, coordinates_1, trueHeading));
                continue;
            }
            if (currentLine.matches("^14\\s+.*")) {
                splitted = currentLine.split("\\s+");
                towerCoordinates = new Coordinates(Double.parseDouble(splitted[1]), Double.parseDouble(splitted[2]));
                continue;
            }
            if (currentLine.matches("^50\\s+.*") ||
                    currentLine.matches("^51\\s+.*") ||
                    currentLine.matches("^52\\s+.*") ||
                    currentLine.matches("^53\\s+.*") ||
                    currentLine.matches("^54\\s+.*") ||
                    currentLine.matches("^55\\s+.*") ||
                    currentLine.matches("^56\\s+.*")) {
                splitted = currentLine.split("\\s+");
                denomination = splitted[2];
                for (int i = 3; i < splitted.length; i++) {
                    if (i == (splitted.length - 1))
                        denomination = denomination.concat(splitted[i]);
                    else
                        denomination = denomination.concat(splitted[i] + " ");
                }
                radioList.add(new RadioStation(denomination, splitted[1]));
            }
        }

        if (towerCoordinates == null) {
            List<Coordinates> coordList = new ArrayList<>();
            if (!landRnwList.isEmpty())
                landRnwList.forEach(runway -> coordList.add(runway.getStartCoordinates()));
            if (!helipadList.isEmpty())
                helipadList.forEach(helipad -> coordList.add(helipad.getCoordinates()));
            if (!waterRnwList.isEmpty())
                waterRnwList.forEach(runway -> coordList.add(runway.getStartCoordinates()));
            towerCoordinates = EarthMath.calculateCentre(coordList);
        }

        landRnwList = List.copyOf(landRnwList);
        helipadList = List.copyOf(helipadList);
        waterRnwList = List.copyOf(waterRnwList);
        radioList = List.copyOf(radioList);

        Port heliport = new Port(icao, name, elevation, towerCoordinates, PortType.HELIPORT, landRnwList, helipadList,
                waterRnwList, radioList);
        synchronized (portMap) {
            portMap.put(icao, heliport);
        }
    }

    /***************
     * NAV SECTION *
     ***************/

    private synchronized void addNavAidToList(NavAid navAid, List<NavAid> list) {
        if (navAid != null)
            list.add(navAid);
    }

    @Override
    public CompletableFuture<List<NavAid>> loadNavAidList() {
        return CompletableFuture.supplyAsync(() -> {
            List<NavAid> navList = new ArrayList<>();

            try (Stream<String> navAidStream = Files.lines(Path.of(NAV_FILE), Charset.forName("ISO-8859-1"))
                    .parallel()) {
                navAidStream.forEach(line -> {
                    if (line.matches("^2\\s+.*")) {
                        Ndb ndb = elaborateNdb(line);
                        addNavAidToList(ndb, navList);
                        return;
                    }
                    if (line.matches("^3\\s+.*")) {
                        Vor vor = elaborateVor(line);
                        addNavAidToList(vor, navList);
                        return;
                    }
                    if (line.matches("^4\\s+.*")) {
                        Localizer loc = elaborateIlsLocalizer(line);
                        addNavAidToList(loc, navList);
                        return;
                    }
                    if (line.matches("^5\\s+.*")) {
                        Localizer loc = elaborateOtherLocalizer(line);
                        addNavAidToList(loc, navList);
                        return;
                    }
                    if (line.matches("^6\\s+.*")) {
                        Glideslope gli = elaborateGlideslope(line);
                        addNavAidToList(gli, navList);
                        return;
                    }
                    if (line.matches("^7\\s+.*") ||
                            line.matches("^8\\s+.*") ||
                            line.matches("^9\\s+.*")) {
                        MarkerBeacon mkr = elaborateMarkerBeacon(line);
                        addNavAidToList(mkr, navList);
                        return;
                    }
                    if (line.matches("^12\\s+.*") ||
                            line.matches("^13\\s+.*")) {
                        Dme dme = elaborateDme(line);
                        addNavAidToList(dme, navList);
                    }
                });
                navAidStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

            return List.copyOf(navList);
        });
    }

    private Ndb elaborateNdb(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        String id = splitted[7];
        String name = splitted[8];

        if (splitted.length > 9) {
            for (int i = 9; i < splitted.length; i++)
                name = name + " " + splitted[i];
        }

        if (splitted[splitted.length - 1].equals("NDB"))
            return new Ndb(id, name, coordinates, elevation, frequency, range);
        else
            return new NdbDme(id, name, coordinates, elevation, frequency, range);
    }

    private Vor elaborateVor(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        double variation = Double.parseDouble(splitted[6]);
        String id = splitted[7];
        String name = splitted[8];

        if (splitted.length > 9) {
            for (int i = 9; i < splitted.length; i++)
                name = name + " " + splitted[i];
        }

        String type = splitted[splitted.length - 1];
        Vor vor;

        switch (type) {
            case "VOR" -> vor = new Vor(id, name, coordinates, elevation, frequency, range, variation);
            case "VORTAC" -> vor = new VorTac(id, name, coordinates, elevation, frequency, range, variation);
            case "VOR-DME" -> vor = new VorDme(id, name, coordinates, elevation, frequency, range, variation);
            default -> {
                return null;
            }
        }

        return vor;
    }

    private Localizer elaborateIlsLocalizer(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        double bearing = Double.parseDouble(splitted[6]);
        String id = splitted[7];
        String icao = splitted[8];
        String runway = splitted[9];
        String name = splitted[10];

        Localizer localizer;

        switch (name) {
            case "ILS-cat-I" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.ILS_CAT_I,
                    frequency, range, bearing, icao, runway);
            case "ILS-cat-II" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.ILS_CAT_II,
                    frequency, range, bearing, icao, runway);
            case "ILS-cat-III" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.ILS_CAT_III,
                    frequency, range, bearing, icao, runway);
            default -> {
                return null;
            }
        }

        return localizer;
    }

    private Localizer elaborateOtherLocalizer(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        double bearing = Double.parseDouble(splitted[6]);
        String id = splitted[7];
        String icao = splitted[8];
        String runway = splitted[9];
        String name = splitted[10];

        Localizer localizer;

        switch (name) {
            case "LOC" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.LOC, frequency, range,
                    bearing, icao, runway);
            case "LDA" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.LDA, frequency, range,
                    bearing, icao, runway);
            case "SDF" -> localizer = new Localizer(id, name, coordinates, elevation, NavAidType.SDF, frequency, range,
                    bearing, icao, runway);
            default -> {
                return null;
            }
        }

        return localizer;
    }

    private Glideslope elaborateGlideslope(String line) {
        String[] splitted = line.split("\\s+");

        // WARNING: there are some glideslope that don't have a frequency.
        if (splitted.length != 11)
            return null;

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        double bearing = Double.parseDouble(splitted[6]);
        String id = splitted[7];
        String icao = splitted[8];
        String runway = splitted[9];
        String name = splitted[10];

        return new Glideslope(id, name, coordinates, elevation, frequency, range, bearing, icao, runway);
    }

    private MarkerBeacon elaborateMarkerBeacon(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        double bearing = Double.parseDouble(splitted[6]);
        String id = splitted[7];
        String airport = splitted[8];
        String runway = splitted[9];
        String name = splitted[10];

        MarkerBeacon marker;

        switch (name) {
            case "OM" -> marker = new MarkerBeacon(id, name, coordinates, elevation, NavAidType.MARKER_BEACON_OM,
                    bearing, airport, runway);
            case "MM" -> marker = new MarkerBeacon(id, name, coordinates, elevation, NavAidType.MARKER_BEACON_MM,
                    bearing, airport, runway);
            case "IM" -> marker = new MarkerBeacon(id, name, coordinates, elevation, NavAidType.MARKER_BEACON_IM,
                    bearing, airport, runway);
            default -> {
                return null;
            }
        }

        return marker;
    }

    private Dme elaborateDme(String line) {
        String[] splitted = line.split("\\s+");

        Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[1]),
                Double.parseDouble(splitted[2]));
        int elevation = Integer.parseInt(splitted[3]);
        String frequency = RadioStation.parseIntegerFrequency(splitted[4]);
        int range = Integer.parseInt(splitted[5]);
        double bias = Double.parseDouble(splitted[6]);
        String id = splitted[7];

        String icao = null;
        String runway = null;
        String name;

        if (splitted.length == 10)
            name = splitted[8] + " " + splitted[9];
        else {
            icao = splitted[8];
            runway = splitted[9];
            name = splitted[10];
            if (splitted.length > 11) {
                for (int i = 11; i < splitted.length; i++)
                    name = name + " " + splitted[i];
            }
        }

        return switch (splitted[splitted.length - 1]) {
            case "DME" -> new Dme(id, name, coordinates, elevation, frequency, range, bias, DmeType.DME, null);
            case "DME-ILS" -> new DmeIls(id, name, coordinates, elevation, frequency, range, bias, icao, runway);
            case "NDB-DME" ->
                new Dme(id, name, coordinates, elevation, frequency, range, bias, DmeType.DME, NavAidType.NDB_DME);
            case "VOR-DME" ->
                new Dme(id, name, coordinates, elevation, frequency, range, bias, DmeType.DME, NavAidType.VOR_DME);
            case "VORTAC" ->
                new Dme(id, name, coordinates, elevation, frequency, range, bias, DmeType.DME, NavAidType.VORTAC);
            case "TACAN" -> new Dme(id, name, coordinates, elevation, frequency, range, bias, DmeType.TACAN, null);
            default -> null;
        };
    }

    /***************
     * FIX SECTION *
     ***************/

    @Override
    public CompletableFuture<List<Fix>> loadFixList() {
        return CompletableFuture.supplyAsync(() -> {
            List<Fix> fixList = new ArrayList<>();

            try (Stream<String> fixStream = Files.lines(Path.of(FIX_FILE), Charset.forName("UTF-8")).parallel()) {
                fixStream.forEach(line -> {
                    if (!line.matches("^\\s?-?[0-9]{2}\\.[0-9]{6}.*"))
                        return;

                    String[] splitted = line.trim().split("\\s+");
                    Coordinates coordinates = new Coordinates(Double.parseDouble(splitted[0]),
                            Double.parseDouble(splitted[1]));
                    String id = splitted[2];
                    Fix fix = new Fix(id, coordinates);

                    synchronized (fixList) {
                        fixList.add(fix);
                    }
                });
                fixStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

            return List.copyOf(fixList);
        });
    }

    /*******************
     * SEGMENT SECTION *
     *******************/

    @Override
    public CompletableFuture<List<AirwaySegment>> loadAirwaySegmentList() {
        return CompletableFuture.supplyAsync(() -> {
            List<AirwaySegment> segmentList = new ArrayList<>();

            try (Stream<String> airwaySegmentStream = Files.lines(Path.of(AWY_FILE), Charset.forName("UTF-8"))
                    .parallel()) {
                airwaySegmentStream.forEach(line -> {
                    if (!line.matches("^[0-9A-Z]{2,5}\\s+[-]?[0-9]{1,3}.*"))
                        return;

                    String[] splitted = line.split("\\s+");

                    String startId = splitted[0];
                    Coordinates startCoordinates = new Coordinates(Double.parseDouble(splitted[1]),
                            Double.parseDouble(splitted[2]));
                    String endId = splitted[3];
                    Coordinates endCoordinates = new Coordinates(Double.parseDouble(splitted[4]),
                            Double.parseDouble(splitted[5]));
                    String typeStr = splitted[6];
                    int baseAltitude = Integer.parseInt(splitted[7]) * 100;
                    int topAltitudeAltitude = Integer.parseInt(splitted[8]) * 100;
                    String segmentId = splitted[9];

                    AirwaySegment airwaySegment;

                    switch (typeStr) {
                        case "1" -> airwaySegment = new AirwaySegment(segmentId, startId, startCoordinates, endId,
                                endCoordinates, AirwaySegmentType.LOW, baseAltitude, topAltitudeAltitude);
                        case "2" -> airwaySegment = new AirwaySegment(segmentId, startId, startCoordinates, endId,
                                endCoordinates, AirwaySegmentType.HIGH, baseAltitude, topAltitudeAltitude);
                        default -> {
                            return;
                        }
                    }

                    synchronized (segmentList) {
                        segmentList.add(airwaySegment);
                    }
                });
                airwaySegmentStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

            return List.copyOf(segmentList);
        });
    }

    /*********************
     * PROCEDURE SECTION *
     *********************/

    @Override
    public CompletableFuture<Map<String, Procedure>> loadProcedureMap() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Procedure> procedureMap = new HashMap<>();
            List<Path> filePathList = new ArrayList<>();

            // Get the file path list
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(Paths.get(PROCEDURE_FOLDER))) {
                for (Path path : stream) {
                    if (!Files.isDirectory(path))
                        filePathList.add(path);
                }
                stream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

            // Elaborate the procedure files
            filePathList.parallelStream().forEach(path -> {
                Procedure newProcedure;
                List<Sid> sidList = new ArrayList<>();
                List<Star> starList = new ArrayList<>();
                List<Approach> approachList = new ArrayList<>();

                DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
                DocumentBuilder db;
                Document doc;

                String icao;

                NodeList sidNodeList;
                NodeList starNodeList;
                NodeList approachNodeList;

                try {
                    db = dbf.newDocumentBuilder();
                    doc = db.parse(new File(path.toString()));
                    dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                    doc.getDocumentElement().normalize();

                    icao = ((Element) doc.getElementsByTagName("Airport").item(0)).getAttribute("ICAOcode");
                    sidNodeList = doc.getElementsByTagName("Sid");
                    starNodeList = doc.getElementsByTagName("Star");
                    approachNodeList = doc.getElementsByTagName("Approach");

                    for (int i = 0; i < sidNodeList.getLength(); i++)
                        sidList.add(manageSidProcedure((Element) sidNodeList.item(i)));
                    for (int i = 0; i < starNodeList.getLength(); i++)
                        starList.add(manageStarProcedure((Element) starNodeList.item(i)));
                    for (int i = 0; i < approachNodeList.getLength(); i++)
                        approachList.add(manageApproachProcedure((Element) approachNodeList.item(i)));

                    newProcedure = new Procedure(icao, List.copyOf(sidList), List.copyOf(starList),
                            List.copyOf(approachList));

                    synchronized (procedureMap) {
                        procedureMap.put(icao, newProcedure);
                    }
                } catch (ParserConfigurationException | SAXException | IOException e) {
                    e.printStackTrace();
                }
            });

            return Map.copyOf(procedureMap);
        });
    }

    private ProcedureWaypoint manageWaypoint(Node waypointNode, MapPointType pointType) {
        Objects.requireNonNull(pointType, "pointType can't be null");

        String id = ((Element) waypointNode).getAttribute("ID");
        String name = null;
        String type = null;
        String latitude = null;
        String longitude = null;
        String speed = null;
        String altitude = null;
        String altitudeConsuetude = null;
        String altitudeRestriction = null;
        String flytype = null;
        String headingCourse = null;
        String headingCourseValue = null;
        String radialToIntercept = null;
        String dmeToIntercept = null;
        String specialTurn = null;
        String hldRadOrInbd = null;
        String hldRadValue = null;
        String hldTurn = null;
        String hldTimeOrDist = null;
        String hldTdValue = null;

        NodeList waypointDataList = waypointNode.getChildNodes();
        Node currentNode;

        for (int i = 0; i < waypointDataList.getLength(); i++) {
            currentNode = waypointDataList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "Name" -> name = currentNode.getTextContent();
                case "Type" -> type = currentNode.getTextContent();
                case "Latitude" -> latitude = currentNode.getTextContent();
                case "Longitude" -> longitude = currentNode.getTextContent();
                case "Speed" -> speed = currentNode.getTextContent();
                case "Altitude" -> altitude = currentNode.getTextContent();
                case "AltitudeCons" -> altitudeConsuetude = currentNode.getTextContent();
                case "AltitudeRestriction" -> altitudeRestriction = currentNode.getTextContent();
                case "Flytype" -> flytype = currentNode.getTextContent();
                case "RadialtoIntercept" -> radialToIntercept = currentNode.getTextContent();
                case "DMEtoIntercept" -> dmeToIntercept = currentNode.getTextContent();
                case "Sp_Turn" -> specialTurn = currentNode.getTextContent();
                case "Hdg_Crs" -> headingCourse = currentNode.getTextContent();
                case "Hdg_Crs_value" -> headingCourseValue = currentNode.getTextContent();
                case "Hld_Rad_or_Inbd" -> hldRadOrInbd = currentNode.getTextContent();
                case "Hld_Rad_value" -> hldRadValue = currentNode.getNodeValue();
                case "Hld_Turn" -> hldTurn = currentNode.getNodeValue();
                case "Hld_Time_or_Dist" -> hldTimeOrDist = currentNode.getNodeValue();
                case "Hld_td_value" -> hldTdValue = currentNode.getNodeValue();
                default -> throw new IllegalArgumentException(
                        "currentNode \"" + currentNode.getNodeName() + "\" is not valid");
            }
        }

        return new WaypointBuilder()
                .setId(id)
                .setName(name)
                .setType(type)
                .setCoordinates(new Coordinates(Double.parseDouble(latitude), Double.parseDouble(longitude)))
                .setSpeed(speed)
                .setAltitude(altitude)
                .setAltitudeConsuetude(altitudeConsuetude)
                .setAltitudeRestriction(altitudeRestriction)
                .setFlytype(flytype)
                .setHeadingCourse(headingCourse)
                .setHeadingCourseValue(headingCourseValue)
                .setRadialToIntercept(radialToIntercept)
                .setDmeToIntercept(dmeToIntercept)
                .setSpecialTurn(specialTurn)
                .setHdlRadOrInbd(hldRadOrInbd)
                .setHldRadValue(hldRadValue)
                .setHldTurn(hldTurn)
                .setHldTimeOrDist(hldTimeOrDist)
                .setHldTdValue(hldTdValue)
                .setPointType(pointType)
                .build();
    }

    private RunwayTransition manageRunwayTransition(Element runwayTransitionElement, MapPointType rnwTrType) {
        String runway = runwayTransitionElement.getAttribute("Runway");
        List<ProcedureWaypoint> runwayTransitionWaypointList = new ArrayList<>();

        NodeList runwayTransitionChildList = runwayTransitionElement.getChildNodes();
        Node currentNode;

        for (int i = 0; i < runwayTransitionChildList.getLength(); i++) {
            currentNode = runwayTransitionChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "RwyTr_Waypoint" -> runwayTransitionWaypointList.add(manageWaypoint(currentNode, rnwTrType));

                default -> throw new IllegalArgumentException(
                        "Runway transition \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new RunwayTransition(runway, List.copyOf(runwayTransitionWaypointList));
    }

    private Sid manageSidProcedure(Element sidElement) {
        List<ProcedureWaypoint> sidWaypointList = new ArrayList<>();
        List<SidTransition> sidTransitionList = new ArrayList<>();
        List<RunwayTransition> runwayTransitionlist = new ArrayList<>();

        String sidName = sidElement.getAttribute("Name");
        String[] splittedRunways = sidElement.getAttribute("Runways").split(",");
        List<String> runways = List.of();

        NodeList sidChildList = sidElement.getChildNodes();
        Node currentNode;

        if (splittedRunways.length >= 1 && !splittedRunways[0].isBlank())
            runways = List.of(splittedRunways);

        for (int i = 0; i < sidChildList.getLength(); i++) {
            currentNode = sidChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "Sid_Waypoint" -> sidWaypointList.add(manageWaypoint(currentNode, MapPointType.SID_WAYPOINT));
                case "Sid_Transition" -> sidTransitionList.add(manageSidTransition((Element) currentNode));
                case "RunwayTransition" -> runwayTransitionlist
                        .add(manageRunwayTransition((Element) currentNode, MapPointType.SID_RUNWAY_TRANSITION));
                default ->
                    throw new IllegalArgumentException("node name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new Sid(sidName, List.copyOf(runways), List.copyOf(sidWaypointList), List.copyOf(sidTransitionList),
                List.copyOf(runwayTransitionlist));
    }

    private SidTransition manageSidTransition(Element sidTransitionElement) {
        String sidTransitionName = sidTransitionElement.getAttribute("Name");
        List<ProcedureWaypoint> sidTransitionWaypointList = new ArrayList<>();

        NodeList sidTransitionChildList = sidTransitionElement.getChildNodes();
        Node currentNode;

        for (int i = 0; i < sidTransitionChildList.getLength(); i++) {
            currentNode = sidTransitionChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "SidTr_Waypoint" ->
                    sidTransitionWaypointList.add(manageWaypoint(currentNode, MapPointType.SID_TRANSITION_WAYPOINT));
                default -> throw new IllegalArgumentException(
                        "Sid transition name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new SidTransition(sidTransitionName, List.copyOf(sidTransitionWaypointList));
    }

    private Star manageStarProcedure(Element starElement) {
        List<ProcedureWaypoint> starWaypointList = new ArrayList<>();
        List<StarTransition> starTransitionList = new ArrayList<>();
        List<RunwayTransition> runwayTransitionList = new ArrayList<>();

        String starName = starElement.getAttribute("Name");
        String[] splittedRunways = starElement.getAttribute("Runways").split(",");
        List<String> runways = List.of();

        NodeList starChildList = starElement.getChildNodes();
        Node currentNode;

        if (splittedRunways.length >= 1 && !splittedRunways[0].isBlank())
            runways = List.of(splittedRunways);

        for (int i = 0; i < starChildList.getLength(); i++) {
            currentNode = starChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "Star_Waypoint" -> starWaypointList.add(manageWaypoint(currentNode, MapPointType.STAR_WAYPOINT));
                case "Star_Transition" -> starTransitionList.add(manageStarTransition((Element) currentNode));
                case "RunwayTransition" -> runwayTransitionList
                        .add(manageRunwayTransition((Element) currentNode, MapPointType.STAR_RUNWAY_TRANSITION));
                default ->
                    throw new IllegalArgumentException("node name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new Star(starName, List.copyOf(runways), List.copyOf(starWaypointList), List.copyOf(starTransitionList),
                List.copyOf(runwayTransitionList));
    }

    private StarTransition manageStarTransition(Element starTransitionElement) {
        String starTransitionName = starTransitionElement.getAttribute("Name");
        List<ProcedureWaypoint> starTransitionWaypointList = new ArrayList<>();

        NodeList starTransitionChildList = starTransitionElement.getChildNodes();
        Node currentNode;

        for (int i = 0; i < starTransitionChildList.getLength(); i++) {
            currentNode = starTransitionChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "StarTr_Waypoint" ->
                    starTransitionWaypointList.add(manageWaypoint(currentNode, MapPointType.STAR_TRANSITION_WAYPOINT));
                default -> throw new IllegalArgumentException(
                        "Sid transition name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new StarTransition(starTransitionName, List.copyOf(starTransitionWaypointList));
    }

    private Approach manageApproachProcedure(Element approachElement) {
        List<ProcedureWaypoint> approachWaypointList = new ArrayList<>();
        List<ApproachTransition> approachTransitionList = new ArrayList<>();

        String approachName = approachElement.getAttribute("Name");

        NodeList approachChildList = approachElement.getChildNodes();
        Node currentNode;

        for (int i = 0; i < approachChildList.getLength(); i++) {
            currentNode = approachChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "App_Waypoint" ->
                    approachWaypointList.add(manageWaypoint(currentNode, MapPointType.APPROACH_WAYPOINT));
                case "App_Transition" -> approachTransitionList.add(manageApproachTransition((Element) currentNode));
                default ->
                    throw new IllegalArgumentException("node name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new Approach(approachName, List.copyOf(approachWaypointList), List.copyOf(approachTransitionList));
    }

    private ApproachTransition manageApproachTransition(Element approachTransitionElement) {
        String approachTransitionName = approachTransitionElement.getAttribute("Name");
        List<ProcedureWaypoint> approachTransitionWaypointList = new ArrayList<>();

        NodeList approachTransitionChildList = approachTransitionElement.getChildNodes();
        Node currentNode;

        for (int i = 0; i < approachTransitionChildList.getLength(); i++) {
            currentNode = approachTransitionChildList.item(i);

            if (currentNode.getNodeType() != Node.ELEMENT_NODE)
                continue;

            switch (currentNode.getNodeName()) {
                case "AppTr_Waypoint" -> approachTransitionWaypointList
                        .add(manageWaypoint(currentNode, MapPointType.APPROACH_TRANSITION_WAYPOINT));
                default -> throw new IllegalArgumentException(
                        "Sid transition name \"" + currentNode.getNodeName() + "\" isn't valid");
            }
        }

        return new ApproachTransition(approachTransitionName, List.copyOf(approachTransitionWaypointList));
    }

    /******************
     * ICAO AREA DATA *
     ******************/

    @Override
    public CompletableFuture<Map<String, String>> loadIcaoMacroAreasData() {
        return CompletableFuture.supplyAsync(() -> {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, String> icaoMacroAreas = mapper.readValue(new File(ICAO_MACRO_AREAS_FILE),
                    new TypeReference<Map<String, String>>() {
                    });
            return icaoMacroAreas;
        });
    }

    @Override
    public CompletableFuture<Map<String, String>> loadIcaoCountryPrefixesData() {
        return CompletableFuture.supplyAsync(() -> {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, String> icaoMacroAreas = mapper.readValue(new File(ICAO_COUNTRY_PREFIX_FILE),
                    new TypeReference<Map<String, String>>() {
                    });
            return icaoMacroAreas;
        });
    }

}
