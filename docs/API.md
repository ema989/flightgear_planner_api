# FlightGear Planner API

Base URL: `http://127.0.0.1:8080`

All endpoints use JSON unless otherwise noted. Airport and procedure identifiers must be four-character uppercase ICAO codes (for example, `EDDF`). Coordinate values use decimal degrees.

## Conventions

- `lat` latitude is in the range `-90` to `90`.
- `lon` longitude is in the range `-180` to `180`.
- `range` must be greater than `0`.
- Empty arrays or searches with no matches commonly return `204 No Content`.
- Validation and missing-parameter failures use `application/problem+json` (`ProblemDetail`) with HTTP `400`.
- Unknown airports, runways, SID, STAR, or approach names return `404` with a `ProblemDetail` body.

## Planes

### List plane models

`GET /api/v1/planes`

Returns the available plane model names.

**Success:** `200 OK`, `string[]`

```json
["Cessna 172", "Beechcraft Baron"]
```

### Get a plane

`GET /api/v1/planes?model={base64url-model}`

| Parameter | Required | Description |
|---|---:|---|
| `model` | Yes | Base64 URL-decoded model name, after which the API URL-decodes it before lookup |

**Success:** `200 OK`

```json
{
  "model": "Cessna 172",
  "fuelFlow_Kg": 25,
  "cruiseSpeed": 120
}
```

**Errors:** `404 Not Found` when the plane is unknown.

## Airports

### List airports

`GET /api/v1/ports`

| Parameter | Required | Description |
|---|---:|---|
| `sortBy` | No | Sort order: `icao` or `name` |

**Success:** `200 OK`, `PortDenominationDTO[]`

```json
[
  {
    "icao": "EDDF",
    "name": "Frankfurt am Main"
  }
]
```

### Search airports

`GET /api/v1/ports/search?query={text}`

| Parameter | Required | Description |
|---|---:|---|
| `query` | Yes | Search text |

**Success:** `200 OK`, `PortDenominationDTO[]`

### Get airport details

`GET /api/v1/ports/{ICAO}`

**Success:** `200 OK`, airport `Port` object containing ICAO, name, elevation, coordinates, port type, runways, helipads, water runways, and radio stations.

**Errors:** `400` for an invalid ICAO format; `404` for an unknown ICAO.

### Get landing zones

`GET /api/v1/ports/{ICAO}/lnd-zones`

Returns all landing zones for the airport.

**Success:** `200 OK`, landing-zone object array.

**Errors:** `404` for an unknown ICAO or if no landing zones exist.

### Get landing zone by designation

`GET /api/v1/ports/{ICAO}/lnd-zones/{designation}`

| Parameter | Required | Description |
|---|---:|---|
| `designation` | Yes | Landing-zone/runway designation, for example `09L` |

**Success:** `200 OK`, landing-zone object.

**Errors:** `404` for an unknown ICAO or landing-zone designation.

### List landing-zone designations

`GET /api/v1/ports/{ICAO}/lnd-zones/designations`

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO or if no designations exist.

### List ICAO macro areas

`GET /api/v1/ports/icao-macro-areas`

**Success:** `200 OK`, object mapping macro-area codes to descriptions.

### Get ICAO macro area

`GET /api/v1/ports/icao-macro-areas?code={code}`

| Parameter | Required | Description |
|---|---:|---|
| `code` | Yes | ICAO macro-area code |

**Success:** `200 OK`, `string`

**No match:** `204 No Content`

### List ICAO country prefixes

`GET /api/v1/ports/icao-country-prefixes`

**Success:** `200 OK`, object mapping country prefixes to country names.

### Get country by ICAO prefix

`GET /api/v1/ports/icao-country-prefixes?prefix={prefix}`

| Parameter | Required | Description |
|---|---:|---|
| `prefix` | Yes | ICAO country prefix |

**Success:** `200 OK`, `string`

**No match:** `204 No Content`

### List airports with procedures

`GET /api/v1/ports/available-procedures`

Returns the sorted list of ICAO codes for which procedure data is available.

**Success:** `200 OK`, `string[]`

### Get all procedures for an airport

`GET /api/v1/ports/{ICAO}/procedures`

**Success:** `200 OK`, procedure object containing SID, STAR, and approach lists.

**Errors:** `404` for an unknown ICAO or if no procedure data exists.

### List SID names

`GET /api/v1/ports/{ICAO}/procedures/sid/names?rnw={designation}`

Filters SIDs suitable for the specified runway.

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO/runway or no matching names.

### List SID transitions

`GET /api/v1/ports/{ICAO}/procedures/sid/{sid}/trans-names`

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO or SID.

### Get a SID

`GET /api/v1/ports/{ICAO}/procedures/sid/{sid}`

**Success:** `200 OK`, SID object containing name, runways, waypoints, transitions, and runway transitions.

### List SIDs

`GET /api/v1/ports/{ICAO}/procedures/sid`

**Success:** `200 OK`, SID object array.

**Errors:** `404` if no SIDs exist.

### List STAR names

`GET /api/v1/ports/{ICAO}/procedures/star/names?rnw={designation}`

Filters STARs suitable for the specified runway.

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO/runway or no matching names.

### List STAR transitions

`GET /api/v1/ports/{ICAO}/procedures/star/{star}/trans-names`

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO or STAR.

### Get a STAR

`GET /api/v1/ports/{ICAO}/procedures/star/{star}`

**Success:** `200 OK`, STAR object containing name, runways, waypoints, transitions, and runway transitions.

### List STARs

`GET /api/v1/ports/{ICAO}/procedures/star`

**Success:** `200 OK`, STAR object array.

**Errors:** `404` if no STARs exist.

### List approach names

`GET /api/v1/ports/{ICAO}/procedures/approach/names`

**Success:** `200 OK`, `string[]`

**Errors:** `404` if no approaches exist.

### List approach transitions

`GET /api/v1/ports/{ICAO}/procedures/approach/{approach}/trans-names`

**Success:** `200 OK`, `string[]`

**Errors:** `404` for an unknown ICAO or approach.

### Get an approach

`GET /api/v1/ports/{ICAO}/procedures/approach/{approach}`

**Success:** `200 OK`, approach object containing name and associated procedure data.

### List approaches

`GET /api/v1/ports/{ICAO}/procedures/approach`

**Success:** `200 OK`, approach object array.

**Errors:** `404` if no approaches exist.

## Map Points

### Search map points by identifier

`GET /api/v1/points?id={id}`

**Success:** `200 OK`, map-point object array.

**No match:** `204 No Content`

### Search map points by location

`GET /api/v1/points?lat={latitude}&lon={longitude}&range={range}`

| Parameter | Required | Description |
|---|---:|---|
| `lat` | Yes | Latitude |
| `lon` | Yes | Longitude |
| `range` | Yes | Positive search range |

**Success:** `200 OK`, map-point object array.

**No match:** `204 No Content`

### Generic map-point search

`GET /api/v1/points?query={text}`

Ports returned by this search are converted to `SimplePortDTO` objects.

**Success:** `200 OK`, mixed map-point object array.

**No match:** `204 No Content`

### Search navigation aids by identifier

`GET /api/v1/points/navaids?id={id}`

**Success:** `200 OK`, navigation-aid array.

**No match:** `204 No Content`

### Search navigation aids by location

`GET /api/v1/points/navaids?lat={latitude}&lon={longitude}&range={range}`

**Success:** `200 OK`, navigation-aid array.

**No match:** `204 No Content`

### Search fixes by identifier

`GET /api/v1/points/fixes?id={id}`

**Success:** `200 OK`, fix array.

**No match:** `204 No Content`

### Search fixes by location

`GET /api/v1/points/fixes?lat={latitude}&lon={longitude}&range={range}`

**Success:** `200 OK`, fix array.

**No match:** `204 No Content`

### Search intersections by identifier

`GET /api/v1/points/intersections?id={id}`

**Success:** `200 OK`, intersection array.

**No match:** `204 No Content`

### Search intersections by location

`GET /api/v1/points/intersections?lat={latitude}&lon={longitude}&range={range}`

**Success:** `200 OK`, intersection array.

**No match:** `204 No Content`

### Search airway segments

`GET /api/v1/points/segment?id={id}`

**Success:** `200 OK`, airway-segment array.

**No match:** `204 No Content`

## Navigation

### List path algorithms

`GET /api/v1/nav/algo`

**Success:** `200 OK`

```json
["A_STAR", "DIJKSTRA"]
```

### List airway segment types

`GET /api/v1/nav/seg`

**Success:** `200 OK`

```json
["HIGH", "LOW"]
```

### Generate a flight plan

`POST /api/v1/nav`

Content-Type: `application/json`

```json
{
  "icaoDep": "EDDF",
  "depLnz": "07C",
  "sid": "TANJI1N",
  "sidTr": "R",
  "icaoArr": "EGLL",
  "arrLnz": "27L",
  "star": "GODLU1G",
  "starTr": "GODLU",
  "approach": "ILS27L",
  "approachTr": "GODLU",
  "airwayType": "HIGH",
  "pathAlgorithm": "A_STAR",
  "speed": "",
  "altitude": "",
  "climbRate": "",
  "descendRatio": ""
}
```

| Field | Type | Description |
|---|---|---|
| `icaoDep` | string | Departure airport ICAO |
| `depLnz` | string | Departure runway/landing-zone designation |
| `sid` | string | SID name, or an empty/null string when none is used |
| `sidTr` | string | SID transition name |
| `icaoArr` | string | Arrival airport ICAO |
| `arrLnz` | string | Arrival runway/landing-zone designation |
| `star` | string | STAR name |
| `starTr` | string | STAR transition name |
| `approach` | string | Approach name |
| `approachTr` | string | Approach transition name |
| `airwayType` | string | `HIGH` or `LOW` |
| `pathAlgorithm` | string | `A_STAR` or `DIJKSTRA` |
| `speed` | string | Cruise TAS in knots (for example `280`) or Mach (for example `0.78`) |
| `altitude` | string | Cruise altitude such as `35000` or `FL350` |
| `climbRate` | string | Climb rate in feet per minute |
| `descendRatio` | string | Descent rate in feet per minute |

**Success:** `200 OK`

```json
{
  "planId": 1,
  "from": "EDDF",
  "to": "EGLL",
  "length": 650.4,
  "estTime": 82.5,
  "depWaypoints": [],
  "routeWaypoints": [],
  "arrWaypoints": [],
  "xmlBase64Flightplan": "..."
}
```

`xmlBase64Flightplan` is the Base64 representation of the generated XML flight plan.

**Errors:** `400 Bad Request` for unknown airports, invalid airway/algorithm values, or invalid profile values.

### Edit the route waypoints of a flight plan

`POST /api/v1/nav/edit`

Send the plan ID and the complete, ordered replacement list for `routeWaypoints`. Departure, arrival, airport, landing-zone, SID, STAR, and approach waypoints are not part of this list and cannot be modified through this endpoint. Database points must identify an existing point by ID, type, and coordinates. For navigation aids, include `navAidType` when needed to distinguish results.

```json
{
  "planId": 1,
  "routePoints": [
    {
      "id": "FIX01",
      "coordinates": { "latitude": 50.0, "longitude": 8.0 },
      "mapPointType": "FIX"
    },
    {
      "id": "CUSTOM",
      "coordinates": { "latitude": 51.0, "longitude": 7.0 },
      "mapPointType": "CUSTOM_POINT"
    }
  ]
}
```

Custom points are represented as `CustomMapPoint` values with `id`, `coordinates`, and `mapPointType: "CUSTOM_POINT"`. The ID defaults to `CUSTOM` if omitted. After the edit, the response contains the updated flight plan, including recalculated waypoint data and XML.

**Errors:** `400 Bad Request` for invalid points or types; `404 Not Found` when the plan ID is expired or unknown.

## Utilities

### Get METAR

`GET /api/v1/utils/metar?ICAO={icao}`

| Parameter | Required | Description |
|---|---:|---|
| `ICAO` | Yes | Airport ICAO code |

**Success:** The upstream HTTP status is returned with a plain-text METAR body.

### Calculate fuel

`POST /api/v1/utils/fuelcalc`

Content-Type: `application/json`

```json
{
  "model": "Cessna 172",
  "cruiseLen": "350",
  "speed": "120",
  "altitude": "FL080",
  "clbRatio": "700",
  "dscRatio": "600"
}
```

| Field | Type | Description |
|---|---|---|
| `model` | string | Exact plane model name |
| `cruiseLen` | string | Cruise distance |
| `speed` | string | TAS in knots or Mach |
| `altitude` | string | Cruise altitude |
| `clbRatio` | string | Climb rate or distance unit accepted by the calculator |
| `dscRatio` | string | Descent rate or distance unit accepted by the calculator |

**Success:** `200 OK`

```json
{
  "taxi": 0,
  "climb": 0,
  "cruise": 0,
  "descend": 0,
  "contingency": 0,
  "reserve": 0,
  "total": 0
}
```

**Errors:** `400` for an unknown plane or invalid numeric/profile values.

### Get magnetic declination

Default date and altitude:

`GET /api/v1/utils/geomag/declination?lat={latitude}&lon={longitude}`

Explicit date and altitude:

`GET /api/v1/utils/geomag/declination?lat={latitude}&lon={longitude}&year={year}&altitude={altitude}`

**Success:** `200 OK`, `double`

### Get magnetic intensity

Default date and altitude:

`GET /api/v1/utils/geomag/intensity?lat={latitude}&lon={longitude}`

Explicit date and altitude:

`GET /api/v1/utils/geomag/intensity?lat={latitude}&lon={longitude}&year={year}&altitude={altitude}`

**Success:** `200 OK`, `double`

### Get component magnetic intensity

`GET /api/v1/utils/geomag/intensity?type={type}&lat={latitude}&lon={longitude}`

Or with an explicit date and altitude:

`GET /api/v1/utils/geomag/intensity?type={type}&lat={latitude}&lon={longitude}&year={year}&altitude={altitude}`

| `type` | Component |
|---|---|
| `horizontal` | Horizontal intensity |
| `vertical` | Vertical intensity |
| `north` | North intensity |
| `east` | East intensity |

**Success:** `200 OK`, `double`

**Errors:** `400` for an unsupported component type.

### Get dip angle

Default date and altitude:

`GET /api/v1/utils/geomag/dip-angle?lat={latitude}&lon={longitude}`

Explicit date and altitude:

`GET /api/v1/utils/geomag/dip-angle?lat={latitude}&lon={longitude}&year={year}&altitude={altitude}`

**Success:** `200 OK`, `double`

## Problem response format

Validation and application errors use RFC 7807 `ProblemDetail` responses. Typical fields include:

```json
{
  "type": "https://api.example.com/errors/icao-not-found",
  "title": "ICAO not found",
  "status": 404,
  "detail": "The ICAO code 'ZZZZ' was not found.",
  "timestamp": "2026-12-07T23:58:36Z"
}
```
