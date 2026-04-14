package com.example.flightgear_planner_api.flightplan;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.example.flightgear_planner_api.air_data.entities.NavAid;
import com.example.flightgear_planner_api.air_data.entities.NavAid.NavAidType;
import com.example.flightgear_planner_api.air_data.entities.Procedure.ProcedureWaypoint;
import com.example.flightgear_planner_api.air_data.enums.MapPointType;
import com.example.flightgear_planner_api.air_data.interfaces.MapPoint;
import com.example.flightgear_planner_api.dto.FlightplanDTO;
import com.example.flightgear_planner_api.dto.WaypointDTO;
import com.example.flightgear_planner_api.utilities.AirDataManager;
import com.example.flightgear_planner_api.utilities.EarthMath;
import com.example.flightgear_planner_api.utilities.NavCalculator.Route;
import com.example.flightgear_planner_api.utilities.TSAGeoMag;

public class Flightplan {

	private final AirDataManager dataManager;

	private String name;
	private String description;
	private String comments;
	private final String from;
	private final String fromLndZone;
	private final String to;
	private final String toLndZone;
	private final String sid;
	private final String sidTransition;
	private final String star;
	private final String starTransition;
	private final String approach;
	private final String approachTransition;
	private final LinkedList<Waypoint> waypointList;
	private volatile boolean isCruiseProfileSet = false;
	private int cruiseAltitudeFt = 0;
	private int cruiseSpeedTas = 0;
	private int climbRatio = 0;
	private int descendRatio = 0;
	private double cruiseLength = 0d;
	private double climbTime = 0d;
	private double cruiseTime = 0d;
	private double descendTime = 0d;
	private final List<MapPointType> procedureTypeCheckArray = Arrays.asList(
			MapPointType.SID_WAYPOINT,
			MapPointType.SID_TRANSITION_WAYPOINT,
			MapPointType.SID_RUNWAY_TRANSITION,
			MapPointType.STAR_WAYPOINT,
			MapPointType.STAR_TRANSITION_WAYPOINT,
			MapPointType.STAR_RUNWAY_TRANSITION,
			MapPointType.APPROACH_WAYPOINT,
			MapPointType.APPROACH_TRANSITION_WAYPOINT);

	public Flightplan(AirDataManager dataManager, Route route) {
		Objects.requireNonNull(dataManager, "dataManager can't be null");
		Objects.requireNonNull(route, "route can't be null");

		this.dataManager = dataManager;

		this.from = route.getFrom();
		this.fromLndZone = route.getFromLdgZone();
		this.to = route.getTo();
		this.toLndZone = route.getToLdgZone();
		this.sid = route.getSid();
		this.sidTransition = route.getSidTransition();
		this.star = route.getStar();
		this.starTransition = route.getStarTransition();
		this.approach = route.getApproach();
		this.approachTransition = route.getApproachTransition();
		this.waypointList = createWaypointList(route.getRoute());

		setAltitudeConstraints();
	}

	private LinkedList<Waypoint> createWaypointList(List<MapPoint> pointlist) {
		LinkedList<Waypoint> wpList = new LinkedList<>();
		TSAGeoMag geoMag = new TSAGeoMag();

		wpList.add(new Waypoint(pointlist.get(0), 0d, 0,
				(int) Math.round(geoMag.getDeclination(pointlist.get(0).getCoordinates().getLatitude(),
						pointlist.get(0).getCoordinates().getLongitude())),
				null));
		for (int i = 1; i < pointlist.size(); i++) {
			MapPoint startPoint = pointlist.get(i - 1);
			MapPoint endpoint = pointlist.get(i);
			double distance = EarthMath.distVincentyNm(startPoint.getCoordinates(), endpoint.getCoordinates());
			double bearing = EarthMath.bearing(startPoint.getCoordinates(), endpoint.getCoordinates());
			double magneticDeclination = geoMag.getDeclination(endpoint.getCoordinates().getLatitude(),
					endpoint.getCoordinates().getLongitude());
			Optional<String> airwayResult = dataManager.getAirway(startPoint, endpoint);
			String airway;

			if (airwayResult.isPresent())
				airway = airwayResult.get();
			else
				airway = null;

			wpList.add(
					new Waypoint(pointlist.get(i), distance, (int) Math.round(bearing),
							(int) Math.round(magneticDeclination), airway));
		}

		return wpList;
	}

	private void setAltitudeConstraints() {
		waypointList.forEach(wp -> {
			if (!procedureTypeCheckArray.contains(wp.getPoint().getMapPointType()))
				return;
			ProcedureWaypoint pWp = (ProcedureWaypoint) wp.getPoint();
			wp.setAltitudeRestriction(pWp.getAltitude());
			wp.setRestrictionType(pWp.getAltitudeRestriction());
		});
	}

	/**************************
	 * GETTER METHODS SECTION *
	 **************************/

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getComments() {
		return comments;
	}

	public String getFrom() {
		return from;
	}

	public String getFromLndZone() {
		return fromLndZone;
	}

	public String getTo() {
		return to;
	}

	public String getToLndZone() {
		return toLndZone;
	}

	public String getSid() {
		return sid;
	}

	public String getSidTransition() {
		return sidTransition;
	}

	public String getStar() {
		return star;
	}

	public String getStarTransition() {
		return starTransition;
	}

	public String getApproach() {
		return approach;
	}

	public String getApproachTransition() {
		return approachTransition;
	}

	public boolean isCruiseProfileSet() {
		return isCruiseProfileSet;
	}

	public int getCruiseAltitudeFt() {
		return cruiseAltitudeFt;
	}

	public int getCruiseSpeedTas() {
		return cruiseSpeedTas;
	}

	public int getClimbRatio() {
		return climbRatio;
	}

	public int getDescendRatio() {
		return descendRatio;
	}

	public List<Waypoint> getWaypointList() {
		return waypointList;
	}

	/************************************
	 * CLASS'S METHODS OVERRIDE SECTION *
	 ************************************/

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();

		builder.append("Name: ");
		if (name != null)
			builder.append(name);
		builder.append("\n");

		builder.append("Description: ");
		if (description != null)
			builder.append(description);
		builder.append("\n");

		builder.append("Comments: ");
		if (comments != null)
			builder.append(comments);
		builder.append("\n");

		builder.append("Destination: ").append(from).append(" -> ").append(to).append("\n");

		builder.append("Sid: ");
		if (sid != null)
			builder.append(sid);
		builder.append("\n");

		builder.append(("Sid transition: "));
		if (sidTransition != null)
			builder.append(sidTransition);
		builder.append("\n");

		builder.append("Star: ");
		if (star != null)
			builder.append(star);
		builder.append("\n");

		builder.append("Star transition: ");
		if (star != null)
			builder.append(starTransition);
		builder.append("\n");

		builder.append("Approach: ");
		if (approach != null)
			builder.append(approach);
		builder.append("\n");

		builder.append("Approach transition: ");
		if (approach != null)
			builder.append(approachTransition);
		builder.append("\n");

		builder.append("Waypoints:\n");
		for (int i = 0; i < waypointList.size(); i++)
			builder.append("\t").append(i).append(". ").append(waypointList.get(i).toString()).append("\n");

		return builder.toString();
	}

	/***************************************
	 * FLIGHTPLAN MANAGING METHODS SECTION *
	 ***************************************/

	public void removeIntersections() {
		if (waypointList == null || waypointList.isEmpty())
			return;

		waypointList.removeIf(wp -> wp.getPoint().getMapPointType().equals(MapPointType.INTERSECTION));

		rebuildWaypointList();
	}

	public void removeFixs() {
		if (waypointList == null || waypointList.isEmpty())
			return;

		waypointList.removeIf(wp -> wp.getPoint().getMapPointType().equals(MapPointType.FIX));

		rebuildWaypointList();
	}

	public void removeNdbs() {
		if (waypointList == null || waypointList.isEmpty())
			return;

		waypointList.removeIf(wp -> {
			if (wp.getPoint().getMapPointType().equals(MapPointType.NAV_AID)) {
				NavAid navaid = (NavAid) wp.getPoint();

				if (navaid.getNavAidType().equals(NavAidType.NDB) || navaid.getNavAidType().equals(NavAidType.NDB_DME))
					return true;
			}
			return false;
		});

		rebuildWaypointList();
		if (waypointList.stream().filter(wp -> wp.getAltitude() == 0d).count() != waypointList.size())
			setCruiseProfile(cruiseAltitudeFt, cruiseSpeedTas, climbRatio, descendRatio);
	}

	public void addWaypoint(MapPoint mapPoint, int index) {
		Objects.requireNonNull(mapPoint, "point can't be null");

		if (index < 1 || index >= (waypointList.size() - 1))
			return;

		waypointList.add(index, new Waypoint(mapPoint));
		rebuildWaypointList();
	}

	public void removeWaypoint(int index) {
		if (waypointList == null || waypointList.isEmpty())
			return;
		if (index < 1 || index >= (waypointList.size() - 1))
			return;

		waypointList.remove(index);
		rebuildWaypointList();
	}

	private void rebuildWaypointList() {
		TSAGeoMag geoMag = new TSAGeoMag();

		for (int i = 1; i < waypointList.size(); i++) {
			MapPoint startPoint = waypointList.get(i - 1).getPoint();
			MapPoint endpoint = waypointList.get(i).getPoint();
			double distance = EarthMath.distVincentyNm(startPoint.getCoordinates(), endpoint.getCoordinates());
			double bearing = EarthMath.bearing(startPoint.getCoordinates(), endpoint.getCoordinates());
			double magneticDeclination = geoMag.getDeclination(
					endpoint.getCoordinates().getLatitude(),
					endpoint.getCoordinates().getLongitude());
			Optional<String> airwayResult = dataManager.getAirway(startPoint, endpoint);
			String airway;
			Waypoint currPoint;

			if (airwayResult.isPresent())
				airway = airwayResult.get();
			else
				airway = null;

			currPoint = waypointList.get(i);
			currPoint.setDistance(distance);
			currPoint.setBearing((int) Math.round(bearing));
			currPoint.setMagneticDeclination((int) Math.round(magneticDeclination));
			currPoint.setAirway(airway);
		}
		setAltitudeConstraints();
	}

	public void setCruiseProfile(int cruiseAltitudeFt, int cruiseSpeedTas, int climbRatio, int descendRatio) {

		this.cruiseAltitudeFt = cruiseAltitudeFt;
		this.cruiseSpeedTas = cruiseSpeedTas;
		this.climbRatio = climbRatio;
		this.descendRatio = descendRatio;

		Waypoint currPoint;
		Waypoint prevPoint;
		double time_in_min;
		double currAltitude = Double.NaN;

		if (climbRatio > 0) {
			// Climb
			for (int i = 0; i < waypointList.size(); i++) {
				currPoint = waypointList.get(i);

				// LandingZone
				if (currPoint.getPoint().getMapPointType().equals(MapPointType.PORT) ||
						currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_START) ||
						currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_END) ||
						currPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_HELIPAD)) {
					if (i < 2) {
						currAltitude = dataManager.getPort(from).get().getElevation();
						currPoint.setAltitude((int) Math.round(currAltitude));
					} else {
						currAltitude = dataManager.getPort(to).get().getElevation();
						currPoint.setAltitude((int) Math.round(currAltitude));
					}
					continue;
				}

				// Climb and cruise
				if (currAltitude < cruiseAltitudeFt) {
					time_in_min = switch (currPoint.getPoint().getMapPointType()) {
						case SID_RUNWAY_TRANSITION -> (currPoint.getDistance() / (cruiseSpeedTas * 0.45)) * 60;
						case SID_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
						case SID_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.60)) * 60;
						default -> (currPoint.getDistance() / (cruiseSpeedTas * 0.75)) * 60;
					};
					currAltitude = currAltitude + climbRatio * time_in_min;
					if (currAltitude >= cruiseAltitudeFt)
						currAltitude = cruiseAltitudeFt;
				}
				currPoint.setAltitude((int) Math.round(currAltitude));
			}
		} else
			waypointList.forEach(point -> point.setAltitude(cruiseAltitudeFt));

		if (descendRatio > 0) {
			// Descend
			for (int i = waypointList.size() - 1; i >= 1; i--) {
				currPoint = waypointList.get(i);
				prevPoint = waypointList.get(i - 1);
				currAltitude = currPoint.getAltitude();

				if (prevPoint.getPoint().getMapPointType().equals(MapPointType.LANDING_ZONE_START))
					continue;

				time_in_min = switch (currPoint.getPoint().getMapPointType()) {
					case STAR_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.75)) * 60;
					case STAR_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
					case STAR_RUNWAY_TRANSITION -> (currPoint.getDistance() / (cruiseSpeedTas * 0.65)) * 60;
					case APPROACH_TRANSITION_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.55)) * 60;
					case APPROACH_WAYPOINT -> (currPoint.getDistance() / (cruiseSpeedTas * 0.55)) * 60;
					default -> (currPoint.getDistance() / (cruiseSpeedTas * 0.85)) * 60;
				};
				currAltitude = currAltitude + descendRatio * time_in_min;
				if (currAltitude > prevPoint.getAltitude() || currAltitude > cruiseAltitudeFt)
					break;
				prevPoint.setAltitude((int) Math.round(currAltitude));
			}
		}

		this.isCruiseProfileSet = true;
		this.cruiseLength = calculateCruiseLength();
		this.climbTime = calculateClimbTime_h();
		this.cruiseTime = calculateCruiseTime_h();
		this.descendTime = calculateDescendTime_h();
	}

	/*******************************************
	 * FLIGHTPLAN EXTRACT DATA METHODS SECTION *
	 *******************************************/

	private double calculateCruiseLength() {
		double distance = 0d;

		if (waypointList == null || waypointList.isEmpty())
			return 0d;

		for (Waypoint point : waypointList)
			distance += point.getDistance();

		return distance;
	}

	private double calculateClimbTime_h() {
		return climbRatio == 0d ? 0d : (double) cruiseAltitudeFt / (double) climbRatio / 60d;
	}

	private double calculateCruiseTime_h() {
		if (!isCruiseProfileSet)
			return 0d;

		double climbLength = (double) cruiseSpeedTas * calculateClimbTime_h();
		double descendLength = (double) cruiseSpeedTas * calculateDescendTime_h();
		double cruiseLength = calculateCruiseLength() - climbLength - descendLength;

		return cruiseLength / cruiseSpeedTas;
	}

	private double calculateDescendTime_h() {
		return descendRatio == 0 ? 0 : ((double) cruiseAltitudeFt / (double) descendRatio / 60d);
	}

	public double getCruiseLength() {
		return cruiseLength;
	}

	public double getClimbTime_h() {
		return climbTime;
	}

	public double getCruiseTime_h() {
		return cruiseTime;
	}

	public double getDescendTime_h() {
		return descendTime;
	}

	public FlightplanDTO toDTO() throws ParserConfigurationException, TransformerException {
		double length = calculateCruiseLength();
		double estTime = calculateCruiseTime_h();
		List<WaypointDTO> wpList = waypointList.stream().map(Waypoint::toDTO).toList();
		String base54Xml = Base64.getEncoder().encodeToString(getXml().getBytes(StandardCharsets.UTF_8));

		return new FlightplanDTO(
				from,
				fromLndZone == null || fromLndZone.isBlank() ? null : fromLndZone,
				to,
				toLndZone == null || toLndZone.isBlank() ? null : toLndZone,
				sid == null || sid.isBlank() ? null : sid,
				sidTransition == null || sidTransition.isBlank() ? null : sidTransition,
				star == null || star.isBlank() ? null : star,
				starTransition == null || starTransition.isBlank() ? null : starTransition,
				approach == null || approach.isBlank() ? null : approach,
				approachTransition == null || approachTransition.isBlank() ? null : approachTransition,
				cruiseAltitudeFt == 0 ? null : cruiseAltitudeFt,
				cruiseSpeedTas == 0 ? null : cruiseSpeedTas,
				climbRatio == 0 ? null : climbRatio,
				descendRatio == 0 ? null : descendRatio,
				length == 0 ? null : length,
				estTime == 0 ? null : estTime,
				wpList,
				base54Xml == null || base54Xml.isBlank() ? null : base54Xml);
	}

	/******************************
	 * XML SEREALIZZATION SECTION *
	 ******************************/

	public String getXml() throws ParserConfigurationException, TransformerException {
		DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
		DocumentBuilder db = dbf.newDocumentBuilder();
		Document doc = db.newDocument();

		// Root
		Element root = doc.createElement("PropertyList");
		doc.appendChild(root);
		{
			// Version
			Element version = doc.createElement("version");
			version.setAttribute("type", "int");
			version.setTextContent("2");
			root.appendChild(version);

			// Departure
			Element departure = doc.createElement("departure");
			root.appendChild(departure);
			{
				Element depAirport = doc.createElement("airport");
				depAirport.setAttribute("type", "string");
				depAirport.setTextContent(from);
				departure.appendChild(depAirport);

				Element sid = doc.createElement("sid");
				sid.setAttribute("type", "string");
				sid.setTextContent(this.sid == null ? "(none)" : this.sid);
				departure.appendChild(sid);

				Element sidTransition = doc.createElement("transition");
				sidTransition.setAttribute("type", "string");
				sidTransition.setTextContent(this.sidTransition == null ? "(none)" : this.sidTransition);
				departure.appendChild(sidTransition);

				Element depRnw = doc.createElement("runway");
				depRnw.setAttribute("type", "string");
				depRnw.setTextContent(fromLndZone);
				departure.appendChild(depRnw);
			}

			// Destination
			Element destination = doc.createElement("destination");
			root.appendChild(destination);
			{
				Element arrAirport = doc.createElement("airport");
				arrAirport.setAttribute("type", "string");
				arrAirport.setTextContent(to);
				destination.appendChild(arrAirport);

				Element star = doc.createElement("star");
				star.setAttribute("type", "string");
				star.setTextContent(this.star == null ? "(none)" : this.star);
				destination.appendChild(star);

				Element starTransition = doc.createElement("transition");
				starTransition.setAttribute("type", "string");
				starTransition.setTextContent(this.starTransition == null ? "(none)" : this.starTransition);
				destination.appendChild(starTransition);

				Element arrRnw = doc.createElement("runway");
				arrRnw.setAttribute("type", "string");
				arrRnw.setTextContent(toLndZone);
				destination.appendChild(arrRnw);
			}

			// Route
			Element route = doc.createElement("route");
			root.appendChild(route);
			{
				// Departure wp
				Element wp = doc.createElement("wp");
				route.appendChild(wp);
				{
					Element type = doc.createElement("type");
					type.setAttribute("type", "string");
					type.setTextContent("runway");
					wp.appendChild(type);

					Element wpDeparture = doc.createElement("departure");
					wpDeparture.setAttribute("type", "bool");
					wpDeparture.setTextContent("true");
					wp.appendChild(wpDeparture);

					Element ident = doc.createElement("ident");
					ident.setAttribute("type", "string");
					ident.setTextContent(fromLndZone);
					wp.appendChild(ident);

					Element icao = doc.createElement("icao");
					icao.setAttribute("type", "string");
					icao.setTextContent(from);
					wp.appendChild(icao);
				}

				AtomicInteger index = new AtomicInteger(1);
				waypointList.forEach(currWp -> {
					currWp.getWaypointAsXmlElement(doc).ifPresent(element -> {
						element.setAttribute("n", Integer.toString(index.getAndIncrement()));
						route.appendChild(element);
					});
				});

				Element arriveWp = doc.createElement("wp");
				arriveWp.setAttribute("n", Integer.toString(index.get()));
				route.appendChild(arriveWp);
				{
					Element type = doc.createElement("type");
					type.setAttribute("type", "string");
					type.setTextContent("runway");
					arriveWp.appendChild(type);

					Element wpDeparture = doc.createElement("arrival");
					wpDeparture.setAttribute("type", "bool");
					wpDeparture.setTextContent("true");
					arriveWp.appendChild(wpDeparture);

					Element ident = doc.createElement("ident");
					ident.setAttribute("type", "string");
					ident.setTextContent(toLndZone);
					arriveWp.appendChild(ident);

					Element icao = doc.createElement("icao");
					icao.setAttribute("type", "string");
					icao.setTextContent(to);
					arriveWp.appendChild(icao);
				}
			}
		}

		TransformerFactory tf = TransformerFactory.newInstance();
		Transformer transformer = tf.newTransformer();
		transformer.setOutputProperty(OutputKeys.INDENT, "yes");
		transformer.setOutputProperty(OutputKeys.METHOD, "xml");
		transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
		transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
		transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

		DOMSource source = new DOMSource(doc);
		StringWriter writer = new StringWriter();
		StreamResult result = new StreamResult(writer);
		transformer.transform(source, result);

		return writer.toString();
	}

}
