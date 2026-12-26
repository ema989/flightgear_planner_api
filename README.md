# FlightGear Planner API

A standalone REST API built with **Java 25** and **Spring Boot** for flight planning, route calculation, fuel estimation, live weather retrieval, and aeronautical dataset queries tailored for the [FlightGear](https://www.flightgear.org/) open-source flight simulator.

The project also includes a lightweight web interface (HTML/CSS/JavaScript) to interact with the API endpoints.

> **Note:** This project is under active development (`0.0.1-SNAPSHOT`). Features, API endpoints, and internal structures may evolve over time.

## ⚠️ Disclaimer & Notice of Non-Affiliation

* **Simulation Use Only:** All aeronautical data, terminal procedures, weather reports, geomagnetic calculations, fuel consumption estimates, and generated flight plans provided by this software are intended **strictly for flight simulation purposes** (FlightGear). **Do not use this software or its outputs for real-world aviation or navigation.**

* **No Warranty & Limitation of Liability:** This software is provided **"AS IS"**, without warranty of any kind, express or implied, including but not limited to the warranties of merchantability, fitness for a particular purpose, accuracy, or non-infringement. The author assumes no responsibility or liability for any errors, data inaccuracies, misuse, or damages arising from the use or inability to use this software.

* **Self-Hosting & Security Responsibility:** This repository provides source code and container definitions for local or self-hosted execution. Anyone choosing to deploy or expose this service on a network or public server does so **entirely at their own risk and responsibility**, including configuring network security, access controls, HTTPS/reverse proxies, and endpoint exposure (such as Spring Boot Actuator).

* **Non-Affiliation:** This project is an independent community tool and is not officially affiliated with, endorsed by, or maintained by the FlightGear development team.

## Features

* **Aeronautical Database Queries:** Search and resolve airports (`apt.dat`), airways (`awy.dat`), waypoints/fixes (`fix.dat`), and radio navigation aids (`nav.dat`).

* **Terminal Procedures:** Support for SID, STAR, and Approach procedures.

* **Live METAR Weather:** Fetch real-time METAR reports for airports via API and web interface.

* **Route & Flight Profile Calculation:** Route generation, geomagnetic declination calculation, and average hourly fuel burn estimation by aircraft model.

* **FlightGear XML Flight Plan Export:** Export and download generated flight plans as XML files compatible with FlightGear's Route Manager.

* **Waypoint Table:** View the complete calculated route in a dedicated web-interface table, including waypoint ID and type, coordinates, altitude, distance, bearing, magnetic declination, and airway.

* **Interactive Route Editing:** Add or delete eligible route waypoints from the table. Search database points by ID/name or insert a custom point using `@ADD_CUSTOM:id,lat,lon` (the ID is optional).

* **Waypoint PDF Export:** Download the waypoint table as a PDF in A4 landscape format, with paginated results and a fixed layout optimized for printing.

* **ICAO Region & Country Mapping:** Lookup of ICAO macro-areas and country prefixes.

* **Built-in Web Frontend:** Simple HTML/CSS/JS client interface served alongside the REST API.

* **Container Ready:** Includes a `Dockerfile` for containerized builds and deployments.

## API Documentation

For detailed information on available REST endpoints, request parameters, and response formats, see the [API Documentation](docs/API.md).

## Tech Stack

* **Language:** Java 25

* **Framework:** Spring Boot 4.2.0 (`WebMVC`, `Validation`, `Actuator`)

* **Build Tool:** Maven

* **Frontend:** HTML, CSS, JavaScript

* **Containerization:** Docker

## Getting Started

### Prerequisites

* **Java 25** (JDK)

* **Maven 3.9+** (or the included Maven Wrapper `./mvnw`)

* **Docker** (optional, for containerized execution)

### Running Locally with Maven

1. Clone the repository:

   ```bash
   git clone https://github.com/ema989/flightgear_planner_api.git
   cd flightgear_planner_api
   ```

2. Build and run the application using Maven Wrapper:

   ```bash
   ./mvnw spring-boot:run
   ```
   *(On Windows, use `mvnw.cmd spring-boot:run`.)*

3. Once started, the API and web interface will be available by default at:

   ```text
   http://127.0.0.1:8080
   ```


### Running with Docker

1. Build the Docker image:

   ```bash
   docker build -t flightgear-planner-api .
   ```

2. Run the container:

   ```bash
   docker run -p 8080:8080 flightgear-planner-api
   ```

## Data Sources, Attributions & Third-Party Notices

This project incorporates third-party open data, public APIs, and public-domain code under their respective terms:

1. **FlightGear Navigation Datasets (`apt.dat`, `awy.dat`, `fix.dat`, `nav.dat`):**

   * Sourced from the [FlightGear](https://www.flightgear.org/) base data package (`fgdata`), distributed under the **GNU General Public License v2 or later (`GPL-2.0-or-later`)**.

2. **Terminal Procedures (SID / STAR / Approach):**

   * Sourced from [`l0k1/fg-navaiddata`](https://github.com/l0k1/fg-navaiddata), shared by the author as non-Navigraph community procedure files free for simulation use (*note: procedure datasets may not reflect current AIRAC cycles*).

3. **Live METAR Weather Data:**

   * Retrieved via the public [NOAA Aviation Weather Center Data API](https://aviationweather.gov/data/api/) (`https://aviationweather.gov/api/data/metar`), whose meteorological data is provided by the U.S. Government / NOAA in the public domain (*subject to the service's fair-use and rate-limiting guidelines*).

4. **Geomagnetic Declination Calculation (`TSAGeoMag`):**

   * Based on `GeoMag.java` (ported to Java by Tim Walker from the NOAA/DoD World Magnetic Model `geomag.c` source code) with Public Domain notices from **Los Alamos National Security, LLC (LANL) / U.S. Department of Energy (DOE)** and the **National Oceanic and Atmospheric Administration (NOAA)**. The original notices are preserved intact in the source file header.

5. **Aircraft Fuel Consumption & ICAO Mapping Files:**

   * Aircraft average hourly fuel burn values and ICAO macro-area/country prefix JSON mappings were compiled specifically for simulation use as indicative estimates.

6. **PDF Generation:**

   * The waypoint table is exported in the browser with [jsPDF](https://github.com/parallax/jsPDF), distributed under the MIT License.

7. **Interactive Map & Tiles:**

   * Map rendering powered by [Leaflet](https://leafletjs.com/) (**BSD 2-Clause License**).
   * Map tile layers (fetched live by the client browser, subject to each provider's terms):
     * **Standard:** [OpenStreetMap](https://www.openstreetmap.org/copyright) (**ODbL** — `© OpenStreetMap contributors`).
     * **Topo:** [OpenTopoMap](https://opentopomap.org/) (**CC-BY-SA**, built on OpenStreetMap/SRTM data).
     * **Satellite:** Esri World Imagery (`Tiles © Esri`).
     * **Dark:** [CARTO](https://carto.com/attributions) (`© CARTO` — *currently requires an API key to display tiles*).

## Screenshots

![Screenshot of the web interface 1](docs/screenshots/web-interface-1.png)
![Screenshot of the web interface 2](docs/screenshots/web-interface-2.png)
![Screenshot of the web interface 3](docs/screenshots/web-interface-3.png)
![Screenshot of the web interface 4](docs/screenshots/web-interface-4.png)
![Screenshot of the web interface 5](docs/screenshots/web-interface-5.png)
![Screenshot of the web interface 6](docs/screenshots/web-interface-6.png)
![PDF example](docs/screenshots/pdf-example.png)

## License

This project is licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)**.

See the [LICENSE](LICENSE) file in the root of this repository for the full license text.