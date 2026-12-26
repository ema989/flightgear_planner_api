/* ═══════════════════════════════════════════════════════════════
   app.js  —  FlightMap Navigation System
   Spring Boot frontend companion
═══════════════════════════════════════════════════════════════ */

'use strict';

// ══════════════════════════════════════════════════════════════
//  Global data
// ══════════════════════════════════════════════════════════════

const globalData = {
  flightplan: null,
  routeIcao: null      // { dep, arr } used in the last successful route calculation
}

let _routeCalcSeq = 0;         // discard results from outdated calculations
let _routeCalculator = null;   // assigned in initUI(): calculateRoute()

// ══════════════════════════════════════════════════════════════
//  MESSAGES — status bar e log
// ══════════════════════════════════════════════════════════════

const MSG = {
  // Status bar
  STATUS_READY: 'READY',
  STATUS_CHECKING_ICAO: 'CHECKING ICAO...',
  STATUS_ICAO_OK: 'ICAO OK',
  STATUS_ICAO_ERROR: 'ICAO NOT FOUND',
  STATUS_CALCULATING: 'CALCULATING ROUTE...',
  STATUS_ROUTE_OK: 'ROUTE READY',
  STATUS_ROUTE_ERROR: 'ROUTE NOT FOUND',
  STATUS_CRUISE_CALC: 'APPLYING CRUISE PROFILE...',
  STATUS_CRUISE_OK: 'CRUISE PROFILE APPLIED',
  STATUS_CRUISE_ERROR: 'CRUISE PROFILE ERROR',
  STATUS_FUEL_CALC: 'CALCULATING FUEL...',
  STATUS_FUEL_OK: 'FUEL CALCULATED',
  STATUS_FUEL_ERROR: 'FUEL CALCULATION ERROR',
  STATUS_NET_ERROR: 'NETWORK ERROR',

  // Log — initializzation
  LOG_INIT: 'FlightMap Navigation System inizializzato.',
  LOG_COMBO_LOAD_OK: (name) => `Combo "${name}" loaded.`,
  LOG_COMBO_LOAD_FAIL: (name) => `Unable to load combo "${name}".`,

  // Log — ICAO
  LOG_ICAO_CHECKING: (icao) => `ICAO verification: ${icao}...`,
  LOG_ICAO_VALID: (icao) => `ICAO ${icao} verified.`,
  LOG_ICAO_INVALID: (icao) => `ICAO ${icao} not found in the database.`,
  LOG_ICAO_NET_ERROR: (icao) => `Network error while checking ${icao}.`,
  LOG_LNDZONE_LOAD_OK: (icao) => `Landing zones loaded for ${icao}.`,
  LOG_LNDZONE_LOAD_FAIL: (icao) => `No landing zones found for ${icao}.`,

  // Log — route
  LOG_CALC_START: (dep, arr) => `Route calculation: ${dep} → ${arr}`,
  LOG_CALC_AUTO: (dep, arr) => `Automatic route recalculation: ${dep} → ${arr}`,
  LOG_CALC_OK: (dep, arr, dist) => `Route ${dep} → ${arr} calculated. Total distance: ${dist} nm.`,
  LOG_CALC_ERROR: 'Route not found.',
  LOG_CALC_NET_ERROR: 'Network error while calculating the route.',

  // Log — cruise profile
  LOG_CRUISE_START: (spd, alt, clb, dsc) =>
    `Cruise profile: speed=${spd} alt=${alt}`
    + (clb ? ` clb=${clb}` : '')
    + (dsc ? ` dsc=${dsc}` : ''),
  LOG_CRUISE_OK: 'Cruise profile applied.',
  LOG_CRUISE_ERROR: 'Invalid cruise profile data.',
  LOG_CRUISE_NET_ERROR: 'Network error while applying the cruise profile.',

  // Log — fuel
  LOG_FUEL_START: (plane) => `Fuel calculation for: ${plane}`,
  LOG_FUEL_OK: (plane, fuel) => `Fuel calculated for ${plane}: ${fuel} lbs (${(fuel * 0.453592).toFixed(2)} Kg).`,
  LOG_FUEL_NO_PLANE: 'Select the aircraft type.',
  LOG_FUEL_NET_ERROR: 'Network error while calculating fuel.',

  // METAR
  METAR_LOADING: 'Searching...',
  METAR_NET_ERROR: 'Network error: service unreachable.',
  METAR_NOT_FOUND: (icao) => `No METAR available for ${icao}.`,
  METAR_SERVER_ERROR: (status) => `Service error (HTTP ${status}).`,
  LOG_METAR_START: (icao) => `METAR request: ${icao}`,
  LOG_METAR_OK: (icao) => `METAR ${icao} received.`,
  LOG_METAR_NOT_FOUND: (icao) => `No METAR available for ${icao}.`,
  LOG_METAR_NET_ERROR: (icao) => `Network error during METAR request for ${icao}.`,
  LOG_METAR_SERVER_ERROR: (icao, status) => `HTTP error ${status} in METAR request for ${icao}.`,
};

// ══════════════════════════════════════════════════════════════
//  CONFIGURATION
// ══════════════════════════════════════════════════════════════

const API_BASE = 'http://127.0.0.1:8080/api/v1';

const TILE_LAYERS = {
  osm: {
    url: 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
    options: { maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/">OpenStreetMap</a>' },
  },
  topo: {
    url: 'https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png',
    options: { maxZoom: 17, attribution: '&copy; <a href="https://opentopomap.org/">OpenTopoMap</a>' },
  },
  satellite: {
    url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
    options: { maxZoom: 19, attribution: '&copy; <a href="https://www.esri.com/">Esri</a>' },
  },
  dark: {
    url: 'https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png',
    options: { maxZoom: 19, attribution: '&copy; <a href="https://carto.com/">CARTO</a>' },
  },
};

const MAP_DEFAULT_CENTER = [45.0, 12.0];
const MAP_DEFAULT_ZOOM = 6;

// ── COMBOBOX — navigazione frecce ────────────────────────────
// Native <select> elements already handle ↑/↓ keys when in focus.
// This block ensures that clicking on a combo box immediately
// gives it focus, enabling keyboard navigation.
function initComboKeyNav() {
  document.querySelectorAll('select.field').forEach(function (sel) {
    sel.addEventListener('mousedown', function () {
      // Focus is handled automatically by the browser; this handler serves as a hook for future extensions.
    });
    // Prevents the sidebar from scrolling when using the arrow keys while a combo box has focus.
    sel.addEventListener('keydown', function (e) {
      if (e.key === 'ArrowUp' || e.key === 'ArrowDown') {
        e.stopPropagation();
      }
    });
  });
}

// ══════════════════════════════════════════════════════════════
//  MAP STATE
// ══════════════════════════════════════════════════════════════

let map;
let currentTileLayer;

const layers = {
  markers: null,
  polylines: null,
  circles: null,
};

// ══════════════════════════════════════════════════════════════
//  ICAO VALIDATION STATUS
//  Boolean flags that track whether the departure (dep) and
//  arrival (arr) locations have been successfully verified via
//  the /ports/{icao} endpoint.
//  btnCalculate is enabled ONLY if both are true.
// ══════════════════════════════════════════════════════════════

let _depIcaoValid = false;
let _arrIcaoValid = false;

function _updateCalculateButton() {
  setField('btnCalculate', _depIcaoValid && _arrIcaoValid);
}

// ══════════════════════════════════════════════════════════════
//  MAP INITIALIZZATION
// ══════════════════════════════════════════════════════════════

function initMap() {
  map = L.map('map', {
    center: MAP_DEFAULT_CENTER,
    zoom: MAP_DEFAULT_ZOOM,
    zoomControl: true,
    worldCopyJump: false,
    maxBoundsViscosity: 1.0,
  });

  map.setMaxBounds(L.latLngBounds(L.latLng(-90, -180), L.latLng(90, 180)));

  layers.markers = L.layerGroup().addTo(map);
  layers.polylines = L.layerGroup().addTo(map);
  layers.circles = L.layerGroup().addTo(map);

  setTileLayer('osm');
}

// ══════════════════════════════════════════════════════════════
//  TILE LAYER
// ══════════════════════════════════════════════════════════════

function setTileLayer(type) {
  const config = TILE_LAYERS[type];
  if (!config) return;
  if (currentTileLayer) map.removeLayer(currentTileLayer);
  currentTileLayer = L.tileLayer(config.url, config.options).addTo(map);
}

// ══════════════════════════════════════════════════════════════
//  MAP — PUBLIC FUNCTIONS
// ══════════════════════════════════════════════════════════════

function resetMap(options) {
  const opts = Object.assign(
    {
      markers: true, polylines: true, circles: true,
      view: true, center: MAP_DEFAULT_CENTER, zoom: MAP_DEFAULT_ZOOM
    },
    options || {}
  );
  if (opts.markers) clearMarkers();
  if (opts.polylines) clearPolylines();
  if (opts.circles) clearCircles();
  if (opts.view) map.setView(opts.center, opts.zoom);
}

function addStandardMarker(lat, lng, color, popupContent) {
  color = color || '#e8a020';
  const icon = L.divIcon({
    className: '',
    html: '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="36" viewBox="0 0 24 36">'
      + '<path d="M12 0C5.373 0 0 5.373 0 12c0 9 12 24 12 24S24 21 24 12C24 5.373 18.627 0 12 0z"'
      + ' fill="' + color + '" stroke="rgba(0,0,0,0.4)" stroke-width="1"/>'
      + '<circle cx="12" cy="12" r="5" fill="rgba(255,255,255,0.7)"/></svg>',
    iconSize: [24, 36], iconAnchor: [12, 36], popupAnchor: [0, -36],
  });
  const marker = L.marker([lat, lng], { icon }).addTo(layers.markers);
  if (popupContent) marker.bindPopup(popupContent);
  return marker;
}

function addCustomMarker(lat, lng, iconHtmlOrUrl, size, popupContent) {
  size = size || [32, 32];
  const icon = iconHtmlOrUrl.trim().charAt(0) === '<'
    ? L.divIcon({
      className: '',
      html: iconHtmlOrUrl,
      iconSize: size,
      iconAnchor: [size[0] / 2, size[1] / 2],   // ← centro dell'icona
      popupAnchor: [0, -size[1] / 2],            // ← popup parte dal bordo superiore
    })
    : L.icon({
      iconUrl: iconHtmlOrUrl,
      iconSize: size,
      iconAnchor: [size[0] / 2, size[1] / 2],   // ← centro dell'icona
      popupAnchor: [0, -size[1] / 2],            // ← popup parte dal bordo superiore
    });
  const marker = L.marker([lat, lng], { icon }).addTo(layers.markers);
  if (popupContent) marker.bindPopup(popupContent);
  return marker;
}

function addMarkerList(defs) {
  if (!Array.isArray(defs) || defs.length === 0) return [];
  const refs = defs.map(function (d) {
    return d.type === 'custom'
      ? addCustomMarker(d.lat, d.lng, d.iconHtml || d.iconUrl || '', d.size, d.popup)
      : addStandardMarker(d.lat, d.lng, d.color, d.popup);
  });
  map.fitBounds(L.featureGroup(refs).getBounds().pad(0.15));
  return refs;
}

function addPolyline(coordsList, options) {
  if (!Array.isArray(coordsList) || coordsList.length < 2) return [];
  const opts = Object.assign(
    { color: '#00c8e0', weight: 2, opacity: 0.9, lineJoin: 'round', lineCap: 'round' },
    options || {}
  );
  return _splitAtAntimeridian(coordsList)
    .filter(function (seg) { return seg.length >= 2; })
    .map(function (seg) { return L.polyline(seg, opts).addTo(layers.polylines); });
}

function _splitAtAntimeridian(coords) {
  const segments = [];
  let current = [coords[0]];
  for (let i = 1; i < coords.length; i++) {
    const prev = current[current.length - 1];
    const curr = coords[i];
    const dLng = curr[1] - prev[1];
    if (Math.abs(dLng) > 180) {
      const lat = (prev[0] + curr[0]) / 2;
      const sign = dLng > 0 ? -1 : 1;
      current.push([lat, 180 * sign * -1]);
      segments.push(current);
      current = [[lat, 180 * sign], curr];
    } else {
      current.push(curr);
    }
  }
  if (current.length) segments.push(current);
  return segments;
}

function addCircleArea(lat, lng, radiusMeters, color, opacity) {
  color = color || '#00c8e0';
  opacity = opacity !== undefined ? opacity : 0.25;
  return L.circle([lat, lng], {
    radius: radiusMeters,
    color: color, weight: 1.5, opacity: 0.7,
    fillColor: color, fillOpacity: opacity,
  }).addTo(layers.circles);
}

function clearMarkers() { layers.markers.clearLayers(); }
function clearPolylines() { layers.polylines.clearLayers(); }
function clearCircles() { layers.circles.clearLayers(); }
function clearAll() { clearMarkers(); clearPolylines(); clearCircles(); }

function removeMapObject(ref) {
  if (!ref) return;
  [layers.markers, layers.polylines, layers.circles].forEach(function (g) {
    if (g.hasLayer(ref)) g.removeLayer(ref);
  });
}

// ══════════════════════════════════════════════════════════════
//  DIALOG
// ══════════════════════════════════════════════════════════════

function showDialog(message) {
  const existing = document.getElementById('appDialog');
  if (existing) existing.remove();

  const overlay = document.createElement('div');
  overlay.id = 'appDialog';
  overlay.className = 'dialog-overlay';
  overlay.innerHTML =
    '<div class="dialog-box" role="alertdialog" aria-modal="true">'
    + '<div class="dialog-message">' + message + '</div>'
    + '<button class="btn btn-primary dialog-ok" id="dialogOkBtn">OK</button>'
    + '</div>';

  document.body.appendChild(overlay);

  const close = function () { overlay.remove(); };
  const okBtn = document.getElementById('dialogOkBtn');
  okBtn.addEventListener('click', close);
  okBtn.focus();

  overlay.addEventListener('keydown', function (e) {
    if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); close(); }
    if (e.key === 'Escape') close();
  });
}

// ══════════════════════════════════════════════════════════════
//  SIDEBAR — granular enable / disable 
// ══════════════════════════════════════════════════════════════

const SIDEBAR_FIELDS = [
  'depIcao', 'depLzone',
  'arrIcao', 'arrLzone',
  'flightType', 'flightPath',
  'sid', 'sidTrans',
  'star', 'starTrans',
  'approach', 'appTrans',
  'btnCalculate', 'btnSaveXml',
  'speed', 'altitude', 'clbRate', 'dscRate',
  'btnAddCruise',
  'plane', 'btnFuel',

];

function setField(id, enabled) {
  const el = document.getElementById(id);
  if (el) el.disabled = !enabled;
  else console.warn('[setField] non trovato: ' + id);
}

function setFields(ids, enabled) { ids.forEach(function (id) { setField(id, enabled); }); }
function setAllFields(enabled) { setFields(SIDEBAR_FIELDS, enabled); }
function isFieldEnabled(id) { const el = document.getElementById(id); return el ? !el.disabled : false; }

// ══════════════════════════════════════════════════════════════
//  SIDEBAR — reading / writing values
// ══════════════════════════════════════════════════════════════

function getSidebarValue(id) { const el = document.getElementById(id); return el ? el.value : null; }
function setSidebarValue(id, val) { const el = document.getElementById(id); if (el) el.value = val; }
function clearSidebarValue(id) { setSidebarValue(id, ''); }

// ══════════════════════════════════════════════════════════════
//  COMBO BOX — peopling
// ══════════════════════════════════════════════════════════════

function _normalizeItems(items) {
  return items.map(function (i) {
    return typeof i === 'string' ? { value: i, label: i } : i;
  });
}

function populateCombo(id, items) {
  const el = document.getElementById(id);
  if (!el) { console.warn('[populateCombo] non trovato: ' + id); return; }
  const ph = el.options[0] ? el.options[0].cloneNode(true) : null;
  el.innerHTML = '';
  if (ph) el.appendChild(ph);
  _normalizeItems(items).forEach(function (item) {
    const opt = document.createElement('option');
    opt.value = item.value;
    opt.textContent = item.label;
    el.appendChild(opt);
  });
  el.selectedIndex = 0;
}

function populateClearableCombo(id, items) {
  const el = document.getElementById(id);
  if (!el) { console.warn('[populateClearableCombo] non trovato: ' + id); return; }
  const ph = el.options[0] ? el.options[0].cloneNode(true) : null;
  el.innerHTML = '';
  if (ph) el.appendChild(ph);

  const clearOpt = document.createElement('option');
  clearOpt.value = '__clear__';
  clearOpt.textContent = '\u2014 Clear \u2014';
  clearOpt.style.cssText = 'font-style:italic; color:var(--text-secondary)';
  el.appendChild(clearOpt);

  _normalizeItems(items).forEach(function (item) {
    const opt = document.createElement('option');
    opt.value = item.value;
    opt.textContent = item.label;
    el.appendChild(opt);
  });
  el.selectedIndex = 0;

  if (!el._clearListenerAttached) {
    el.addEventListener('change', function () {
      if (el.value === '__clear__') el.selectedIndex = 0;
    });
    el._clearListenerAttached = true;
  }
}

const populateDepLzone = function (i) { populateClearableCombo('depLzone', i); };
const populateArrLzone = function (i) { populateClearableCombo('arrLzone', i); };
const populateType = function (i) { populateCombo('flightType', i); };
const populatePath = function (i) { populateCombo('flightPath', i); };
const populateSid = function (i) { populateClearableCombo('sid', i); };
const populateSidTrans = function (i) { populateClearableCombo('sidTrans', i); };
const populateStar = function (i) { populateClearableCombo('star', i); };
const populateStarTrans = function (i) { populateClearableCombo('starTrans', i); };
const populateApproach = function (i) { populateClearableCombo('approach', i); };
const populateAppTrans = function (i) { populateClearableCombo('appTrans', i); };
const populatePlane = function (i) { populateCombo('plane', i); };

// ══════════════════════════════════════════════════════════════
//  API — calls to the Spring Boot backend
// ══════════════════════════════════════════════════════════════

async function apiFetch(endpoint, options) {
  options = options || {};
  try {
    const response = await fetch(API_BASE + endpoint, {
      headers: Object.assign(
        { 'Content-Type': 'application/json', 'Accept': 'application/json' },
        options.headers || {}
      ),
      ...options,
    });
    const status = response.status;
    const ok = response.ok;
    const contentType = response.headers.get('content-type') || '';
    const data = contentType.includes('application/json')
      ? await response.json()
      : await response.text();
    return { status, ok, data };
  } catch (err) {
    console.error('[apiFetch] Network error:', err);
    return { status: 0, ok: false, data: null, error: err.message };
  }
}

// ══════════════════════════════════════════════════════════════
//  ICAO FIELD
//
//  Verification is performed via GET /ports/{icao}.
//  - HTTP 200  → Valid ICAO
//  - HTTP 404  → ICAO not found → red border + tooltip
//  - Other errors / network issues → no error displayed (silent failure)
//
//  btnCalculate is enabled ONLY when BOTH ICAO fields have been
//  successfully verified.
//  If a field’s input drops below 4 characters, the
//  corresponding flag is reset, and btnCalculate is immediately
//  disabled.
// ══════════════════════════════════════════════════════════════

function initIcaoField(id, onComplete) {
  const el = document.getElementById(id);
  if (!el) { console.warn('[initIcaoField] non trovato: ' + id); return; }

  el.addEventListener('input', function () {
    const raw = el.value;
    const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '');

    // Correction of invalid characters
    if (el.value !== clean) {
      const pos = Math.max(0, el.selectionStart - (raw.length - clean.length));
      el.value = clean;
      try { el.setSelectionRange(pos, pos); } catch (_) { }
    }

    // Fewer than 4 characters: clear error and flag, disable Calculate
    if (clean.length < 4) {
      _clearIcaoError(el);

      if (id === 'depIcao') {
        _depIcaoValid = false;
        setFields(['depLzone', 'sid', 'sidTrans'], false);
        populateDepLzone([]);
        populateSid([]);
        populateSidTrans([]);
      }
      if (id === 'arrIcao') {
        _arrIcaoValid = false;
        setFields(['arrLzone', 'star', 'starTrans', 'approach', 'appTrans'], false);
        populateArrLzone([]);
        populateStar([]);
        populateStarTrans([]);
        populateApproach([]);
        populateAppTrans([]);
      }

      // Disable Calculate if either of the two flags is false
      _updateCalculateButton();
      return;
    }

    // At the 4th character: check for existence, then callback
    if (clean.length === 4) {
      checkIcaoExistence(clean, el);
      if (typeof onComplete === 'function') onComplete(clean);
    }
  });
}

// ── checkIcaoExistence ────────────────────────────────────────
//  GET /ports/{icao}
//  404  → ICAO error not found
//  200  → valid ICAO
//  other / network → silent failure (does not block the user)
// ─────────────────────────────────────────────────────────────
async function checkIcaoExistence(icao, elOrId) {
  const el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
  if (!el) return;

  const isDep = (el.id === 'depIcao');

  log(MSG.LOG_ICAO_CHECKING(icao));
  setStatus(MSG.STATUS_CHECKING_ICAO);

  try {
    const response = await fetch(
      API_BASE + '/ports/' + encodeURIComponent(icao)
    );

    if (response.status === 404) {
      _setIcaoError(el, 'ICAO code "' + icao + '" not found in the database.');
      if (isDep) { _depIcaoValid = false; } else { _arrIcaoValid = false; }
      log(MSG.LOG_ICAO_INVALID(icao));
      setStatus(MSG.STATUS_ICAO_ERROR);

    } else if (response.ok) {
      _clearIcaoError(el);
      log(MSG.LOG_ICAO_VALID(icao));
      setStatus(MSG.STATUS_ICAO_OK);

      if (isDep) {
        _depIcaoValid = true;
        const lndZoneArray = await fetchLandingZonesByIcao(icao);
        if (lndZoneArray.length > 0) {
          populateDepLzone(lndZoneArray);
          setField('depLzone', true);
          log(MSG.LOG_LNDZONE_LOAD_OK(icao));
        } else {
          log(MSG.LOG_LNDZONE_LOAD_FAIL(icao));
        }
      } else {
        _arrIcaoValid = true;
        const lndZoneArray = await fetchLandingZonesByIcao(icao);
        if (lndZoneArray.length > 0) {
          populateArrLzone(lndZoneArray);
          setField('arrLzone', true);
          log(MSG.LOG_LNDZONE_LOAD_OK(icao));
        } else {
          log(MSG.LOG_LNDZONE_LOAD_FAIL(icao));
        }
      }
    }

  } catch (err) {
    console.warn('[checkIcaoExistence] Network error:', err.message);
    log(MSG.LOG_ICAO_NET_ERROR(icao));
    setStatus(MSG.STATUS_NET_ERROR);
  }

  _updateCalculateButton();
}

function _setIcaoError(el, message) {
  el.classList.add('icao-error');
  _showIcaoTooltip(el, message);
}

function _clearIcaoError(el) {
  el.classList.remove('icao-error');
  _hideIcaoTooltip(el);
}

// ── Tooltip ICAO ──────────────────────────────────────────────
//  The tooltip is inserted as a child of the field's parent
//  .field-row, after the last element in that row.
//  This allows it to flow beneath the entire row without
//  altering the dimensions of the input fields.
// ─────────────────────────────────────────────────────────────
function _showIcaoTooltip(el, message) {
  _hideIcaoTooltip(el);

  const tip = document.createElement('div');
  tip.className = 'icao-tooltip';
  tip.id = 'tooltip_' + el.id;
  tip.textContent = message;

  // Inserted as the last child of .field-row: position:absolute
  // places it below the row without affecting the flex layout of
  // the adjacent fields.
  const row = el.closest('.field-row');
  if (row) {
    row.appendChild(tip);
  } else {
    el.insertAdjacentElement('afterend', tip);
  }
}

function _hideIcaoTooltip(el) {
  const tip = document.getElementById('tooltip_' + el.id);
  if (tip) tip.remove();
}

// ══════════════════════════════════════════════════════════════
//  XML SAVING
// ══════════════════════════════════════════════════════════════

function buildXmlContent() {
  if (globalData.flightplan == null)
    return null;
  return atob(globalData.flightplan.xmlBase64Flightplan);
}

function saveFlightPlanXml() {
  const dep = (getSidebarValue('depIcao') || 'DEP').trim();
  const arr = (getSidebarValue('arrIcao') || 'ARR').trim();
  const filename = 'flightplan_' + dep + '_' + arr + '.xml';

  let xmlContent;
  try {
    xmlContent = buildXmlContent();
    if (xmlContent == null)
      return;
    console.info("XML:\n" + xmlContent);
  } catch (err) {
    console.error('[saveFlightPlanXml] Error during XML generation:', err);
    showDialog('Unable to generate the XML file.');
    return;
  }

  const blob = new Blob([xmlContent], { type: 'application/xml;charset=utf-8' });
  const url = URL.createObjectURL(blob);

  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.style.display = 'none';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);

  // Free the memory after a short delay
  setTimeout(function () { URL.revokeObjectURL(url); }, 10000);

  log('Piano di volo salvato come: ' + filename);
}

// ══════════════════════════════════════════════════════════════
//  UTILITY
// ══════════════════════════════════════════════════════════════

function log(msg) {
  const el = document.getElementById('logOutput');
  if (el) {
    const ts = new Date().toTimeString().slice(0, 8);
    // Create a line as a plain text node: no innerHTML, no
    // spell-check, no browser underlines.
    const line = document.createElement('div');
    line.className = 'log-line';
    line.textContent = '[' + ts + '] ' + msg;
    el.appendChild(line);
    el.scrollTop = el.scrollHeight;
  }
  console.log('[FlightMap]', msg);
}

function setStatus(text) {
  const el = document.getElementById('statusIndicator');
  if (el) el.textContent = '\u25CF ' + text;
}

// ══════════════════════════════════════════════════════════════
//  UI EVENTS
// ══════════════════════════════════════════════════════════════

function initUI() {

  // ── ICAO FIELDS ───────────────────────────────────────────
  initIcaoField('depIcao');
  initIcaoField('arrIcao');

  // ── THEME TOGGLE ──────────────────────────────────────────
  const themeToggle = document.getElementById('themeToggle');
  const themeIcon = document.getElementById('themeIcon');
  themeToggle.addEventListener('click', function () {
    const isDark = document.body.classList.toggle('dark-mode');
    document.body.classList.toggle('light-mode', !isDark);
    themeIcon.textContent = isDark ? '\u2600' : '\u263E';
  });

  // ── SIDEBAR TOGGLE ────────────────────────────────────────
  const sidebar = document.getElementById('sidebar');
  const sidebarToggle = document.getElementById('sidebarToggle');
  const toggleIcon = document.getElementById('sidebarToggleIcon');
  sidebarToggle.addEventListener('click', function () {
    const isOpen = sidebar.classList.toggle('open');
    sidebar.classList.toggle('closed', !isOpen);
    toggleIcon.textContent = isOpen ? '\u25C0' : '\u25B6';
    document.body.classList.toggle('sidebar-closed', !isOpen);
    setTimeout(function () { map.invalidateSize(); }, 250);
  });

  // ── MAP TYPE SELECT ───────────────────────────────────────
  document.getElementById('mapTypeSelect').addEventListener('change', function (e) {
    setTileLayer(e.target.value);
  });

  // ── CRUISE PROFILE FIELD VALIDATORS ───────────────────────
  function isValidSpeed(v) {
    if (!v || !v.trim()) return false;
    return /^\d+(\.\d+)?$/.test(v.trim()) && parseFloat(v) > 0;
  }

  function isValidAltitude(v) {
    if (!v || !v.trim()) return false;
    var s = v.trim().toUpperCase();
    if (/^FL(\d+)$/.test(s)) return parseInt(s.slice(2), 10) > 0;
    return /^\d+$/.test(s) && parseInt(s, 10) > 0;
  }

  function isValidRate(v) {
    if (!v || !v.trim()) return false;
    return /^\d+$/.test(v.trim()) && parseInt(v, 10) > 0;
  }

  function updateCruiseButtonState() {
    var speedOk = isValidSpeed(getSidebarValue('speed'));
    var altOk = isValidAltitude(getSidebarValue('altitude'));
    setField('btnAddCruise', speedOk && altOk);
  }

  function _attachCruiseFieldValidator(id, fn) {
    var el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('input', function () {
      var v = el.value;
      if (v === '' || fn(v)) {
        el.classList.remove('icao-error');
      } else {
        el.classList.add('icao-error');
      }
      updateCruiseButtonState();
    });
  }

  _attachCruiseFieldValidator('speed', isValidSpeed);
  _attachCruiseFieldValidator('altitude', isValidAltitude);
  _attachCruiseFieldValidator('clbRate', isValidRate);
  _attachCruiseFieldValidator('dscRate', isValidRate);

  // ── ALTITUDE FIELD ────────────────────────────────────────

  const altEl = document.getElementById('altitude');

  altEl.addEventListener('input', () => {
    const currValue = altEl.value;
    altEl.value = currValue.toUpperCase();
  });

  // ── CALCULATE ─────────────────────────────────────────────
  document.getElementById('btnCalculate').addEventListener('click', function () {
    calculateRoute({ auto: false });
  });

  // auto = true → recalculation triggered by a change in landing
  // zone: the map view (center and zoom level) remains unchanged.
  async function calculateRoute(opts) {
    const auto = !!(opts && opts.auto);
    const seq = ++_routeCalcSeq;
    const dep = (getSidebarValue('depIcao') || '').trim();
    const arr = (getSidebarValue('arrIcao') || '').trim();
    if (!dep || !arr) {
      log(MSG.LOG_CALC_ERROR);
      return;
    }

    clearFuelBreakdown();
    clearCruiseEstTime();
    clearRouteLength();
    log(auto ? MSG.LOG_CALC_AUTO(dep, arr) : MSG.LOG_CALC_START(dep, arr));
    setStatus(MSG.STATUS_CALCULATING);

    const requestObj = getRutePlanningData();

    try {
      const response = await fetch(API_BASE + '/nav', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(requestObj)
      });

      if (!response.ok) {
        console.warn(response.status);
        log(MSG.LOG_CALC_ERROR);
        setStatus(MSG.STATUS_ROUTE_ERROR);
        showDialog('Route not found.');
        return;
      }

      const data = await response.json();
      if (seq !== _routeCalcSeq) return;     // a more recent calculation has been initiated.
      console.info(data);
      globalData.flightplan = data;
      globalData.routeIcao = { dep: dep, arr: arr };
      printRoute(data, { keepView: auto });
      renderRouteLength(data.length);

      const dist = data.length != null ? data.length.toFixed(1) : '—';
      log(MSG.LOG_CALC_OK(dep, arr, dist));
      setStatus(MSG.STATUS_ROUTE_OK);
      setField('btnSaveXml', true);
      setFields(['speed', 'altitude', 'clbRate', 'dscRate'], true);
      setField('btnAddCruise', false);

    } catch (err) {
      console.error(err);
      log(MSG.LOG_CALC_NET_ERROR);
      setStatus(MSG.STATUS_NET_ERROR);
    }
  }

  _routeCalculator = calculateRoute;

  function getRutePlanningData() {
    return {
      icaoDep: getSidebarValue('depIcao').trim(),
      depLnz: getSidebarValue('depLzone').trim(),
      sid: getSidebarValue('sid').trim(),
      sidTr: getSidebarValue('sidTrans').trim(),
      icaoArr: getSidebarValue('arrIcao').trim(),
      arrLnz: getSidebarValue('arrLzone').trim(),
      star: getSidebarValue('star').trim(),
      starTr: getSidebarValue('starTrans').trim(),
      approach: getSidebarValue('approach').trim(),
      approachTr: getSidebarValue('appTrans').trim(),
      airwayType: getSidebarValue('flightType').trim(),
      pathAlgorithm: getSidebarValue('flightPath').trim(),
      speed: getSidebarValue('speed').trim(),
      altitude: getSidebarValue('altitude').trim(),
      climbRate: getSidebarValue('clbRate').trim(),
      descendRate: getSidebarValue('dscRate').trim()
    };
  }

  function getFuelPlanningData() {
    return {
      model: getSidebarValue('plane'),
      cruiseLen: globalData.flightplan.length,
      speed: getSidebarValue('speed').trim(),
      altitude: getSidebarValue('altitude').trim(),
      clbRate: getSidebarValue('clbRate').trim(),
      dscRate: getSidebarValue('dscRate').trim()
    }
  }

  // ── SAVE XML ─────────────────────────────────────────────────
  document.getElementById('btnSaveXml').addEventListener('click', function () {
    if (!globalData.flightplan) {
      log('Nessun piano di volo da salvare.');
      return;
    }
    saveFlightPlanXml();
  });

  // ── ADD CRUISE PROFILE ────────────────────────────────────
  document.getElementById('btnAddCruise').addEventListener('click', async function () {
    const speed = getSidebarValue('speed');
    const altitude = getSidebarValue('altitude');
    const clbRate = getSidebarValue('clbRate');
    const dscRate = getSidebarValue('dscRate');

    if (!isValidSpeed(speed)) {
      showDialog('Invalid speed. Enter a positive number (es. 250 o 450.5).');
      return;
    }
    if (!isValidAltitude(altitude)) {
      showDialog('Altitude non valida. Inserire un intero positivo o un livello di volo (ex. FL350).');
      return;
    }
    if (clbRate && !isValidRate(clbRate)) {
      showDialog('Invalid Clb rate. Enter a positive integer.');
      return;
    }
    if (dscRate && !isValidRate(dscRate)) {
      showDialog('Invalid Dsc rate. Enter a positive integer.');
      return;
    }

    clearFuelBreakdown();
    clearCruiseEstTime();
    clearRouteLength();
    log(MSG.LOG_CRUISE_START(speed, altitude, clbRate, dscRate));
    setStatus(MSG.STATUS_CRUISE_CALC);

    const requestObj = getRutePlanningData();

    try {
      const response = await fetch(API_BASE + '/nav', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(requestObj)
      });

      if (!response.ok) {
        console.warn(response.status);
        log(MSG.LOG_CRUISE_ERROR);
        setStatus(MSG.STATUS_CRUISE_ERROR);
        showDialog('Cruise profile data not valid.');
        return;
      }

      const data = await response.json();
      console.info(data);
      globalData.flightplan = data;
      printRoute(data, { keepView: true });
      renderRouteLength(data.length);
      renderCruiseEstTime(data.estTime);

      log(MSG.LOG_CRUISE_OK);
      setStatus(MSG.STATUS_CRUISE_OK);
      setFields(['plane', 'btnFuel', 'logOutput'], true);

    } catch (err) {
      console.error(err);
      log(MSG.LOG_CRUISE_NET_ERROR);
      setStatus(MSG.STATUS_NET_ERROR);
    }
  });

  // ── CALCULATE FUEL ────────────────────────────────────────
  document.getElementById('btnFuel').addEventListener('click', async function () {
    const plane = getSidebarValue('plane');
    if (!plane) {
      log(MSG.LOG_FUEL_NO_PLANE);
      return;
    }

    clearFuelBreakdown();
    log(MSG.LOG_FUEL_START(plane));
    setStatus(MSG.STATUS_FUEL_CALC);

    const requestObj = getFuelPlanningData();

    try {
      const response = await fetch(API_BASE + '/utils/fuelcalc', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(requestObj)
      });

      if (response.ok) {
        const data = await response.json();
        console.info(data);
        const fuel = data.total != null ? data.total.toFixed(2) : '—';
        log(MSG.LOG_FUEL_OK(plane, fuel));
        renderFuelBreakdown(data);
        setStatus(MSG.STATUS_FUEL_OK);
      } else {
        clearFuelBreakdown();
        log(MSG.LOG_FUEL_NET_ERROR);
        setStatus(MSG.STATUS_FUEL_ERROR);
      }

    } catch (err) {
      console.warn('[btnFuel] Network error:', err.message);
      clearFuelBreakdown();
      log(MSG.LOG_FUEL_NET_ERROR);
      setStatus(MSG.STATUS_NET_ERROR);
    }
  });
}


// ══════════════════════════════════════════════════════════════
//  FETCH & POPULATE
// ══════════════════════════════════════════════════════════════

async function fetchFlightType() {
  try {
    const response = await fetch(API_BASE + '/nav/seg');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchFlightType] Network error:', err.message);
    return [];
  }
}

async function setFlightTypeComboBox() {
  const array = await fetchFlightType();
  if (array.length === 0) {
    log(MSG.LOG_COMBO_LOAD_FAIL('Flight Type'));
    return;
  }
  populateType(array);
  document.getElementById('flightType').selectedIndex = 1;
  setField('flightType', true);
  log(MSG.LOG_COMBO_LOAD_OK('Flight Type'));
}

async function fetchFlightPath() {
  try {
    const response = await fetch(API_BASE + '/nav/algo');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchFlightPath] Network error:', err.message);
    return [];
  }
}

async function setFlightPathComboBox() {
  const array = await fetchFlightPath();
  if (array.length === 0) {
    log(MSG.LOG_COMBO_LOAD_FAIL('Flight Path'));
    return;
  }
  populatePath(array);
  document.getElementById('flightPath').selectedIndex = 1;
  setField('flightPath', true);
  log(MSG.LOG_COMBO_LOAD_OK('Flight Path'));
}

async function fetchLandingZonesByIcao(icao) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/lnd-zones/designations');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchLandingZonesByIcao] Network error:', err.message);
    return [];
  }
}

async function fetchSidDenominations(icao, rnw) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/sid/names?rnw=' + rnw);
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchSidDenominations] Network error:', err.message);
    return [];
  }
}

// Automatic recalculation after changing a landing zone:
// triggers only if a route has already been calculated and the
// departure/arrival ICAO codes are the same as those from the
// last calculation. Does not re-center the map.
async function maybeAutoRecalcRoute() {
  const ref = globalData.routeIcao;
  if (!globalData.flightplan || !ref || typeof _routeCalculator !== 'function') return;
  if (!_depIcaoValid || !_arrIcaoValid) return;
  const dep = (getSidebarValue('depIcao') || '').trim();
  const arr = (getSidebarValue('arrIcao') || '').trim();
  if (dep !== ref.dep || arr !== ref.arr) return;
  await _routeCalculator({ auto: true });
}

let _depLzoneSeq = 0;
let _arrLzoneSeq = 0;

function setDepartureLandingZoneListener() {
  const el = document.getElementById('depLzone');
  const icaoEl = document.getElementById('depIcao');
  el.addEventListener('change', async () => {
    const seq = ++_depLzoneSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;                  // the value '__clear__' must not be included in the request
      populateSid([]);
      populateSidTrans([]);
      setFields(['sid', 'sidTrans'], false);
      await maybeAutoRecalcRoute();
      return;
    }
    const sidArray = await fetchSidDenominations(icaoEl.value, el.value);
    if (seq !== _depLzoneSeq) return;        // selection passed
    // The previous SID/transition is no longer valid for the new runway
    populateSid(sidArray);
    populateSidTrans([]);
    setField('sid', sidArray.length > 0);
    setField('sidTrans', false);
    await maybeAutoRecalcRoute();
  });
}


async function fetchSidTransitionDenominations(icao, sid) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/sid/' + sid + '/trans-names');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchSidTransitionDenominations] Errore di rete:', err.message);
    return [];
  }
}

let _sidSeq = 0;

function setSidListener() {
  const el = document.getElementById('sid');
  const icaoEl = document.getElementById('depIcao');
  el.addEventListener('change', async () => {
    const seq = ++_sidSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;                  // the value '__clear__' must not be included in the request
      populateSidTrans([]);
      setField('sidTrans', false);
      await maybeAutoRecalcRoute();
      return;
    }
    const sidTrArray = await fetchSidTransitionDenominations(icaoEl.value, el.value);
    if (seq !== _sidSeq) return;             // selection passed
    // The previous transition no longer applies to the new SID
    populateSidTrans(sidTrArray);
    setField('sidTrans', sidTrArray.length > 0);
    await maybeAutoRecalcRoute();
  });
}


async function fetchStarDenominations(icao, rnw) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/star/names?rnw=' + rnw);
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchStarDenominations] Network error:', err.message);
    return [];
  }
}

async function fetchApproachDenominations(icao) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/approach/names');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchApproachDenominations] Network error:', err.message);
    return [];
  }
}


function setArriveLandingZoneListener() {
  const el = document.getElementById('arrLzone');
  const icaoEl = document.getElementById('arrIcao');
  el.addEventListener('change', async () => {
    const seq = ++_arrLzoneSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;                  // the value '__clear__' must not be included in the request
      populateStar([]);
      populateStarTrans([]);
      populateApproach([]);
      populateAppTrans([]);
      setFields(['star', 'starTrans', 'approach', 'appTrans'], false);
      await maybeAutoRecalcRoute();
      return;
    }
    const starArray = await fetchStarDenominations(icaoEl.value, el.value);
    if (seq !== _arrLzoneSeq) return;        // selection passed
    const appArray = await fetchApproachDenominations(icaoEl.value);
    if (seq !== _arrLzoneSeq) return;
    // The STAR/approach and any preceding transitions are no longer valid
    populateStar(starArray);
    populateStarTrans([]);
    populateApproach(appArray);
    populateAppTrans([]);
    setField('star', starArray.length > 0);
    setField('starTrans', false);
    setField('approach', appArray.length > 0);
    setField('appTrans', false);
    await maybeAutoRecalcRoute();
  });
}

async function fetchStarTransitionDenominations(icao, star) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/star/' + star + '/trans-names');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchStarTransitionDenominations] Network error:', err.message);
    return [];
  }
}


let _starSeq = 0;

function setStarListener() {
  const el = document.getElementById('star');
  const icaoEl = document.getElementById('arrIcao');
  el.addEventListener('change', async () => {
    const seq = ++_starSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;
      populateStarTrans([]);
      setField('starTrans', false);
      await maybeAutoRecalcRoute();
      return;
    }
    const starTrArray = await fetchStarTransitionDenominations(icaoEl.value, el.value);
    if (seq !== _starSeq) return;
    populateStarTrans(starTrArray);
    setField('starTrans', starTrArray.length > 0);
    await maybeAutoRecalcRoute();
  });
}


async function fetchApproachTransitionDenominations(icao, app) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/approach/' + app + '/trans-names');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchApproachTransitionDenominations] Network error:', err.message);
    return [];
  }
}


let _appSeq = 0;

function setApproachListener() {
  const el = document.getElementById('approach');
  const icaoEl = document.getElementById('arrIcao');
  el.addEventListener('change', async () => {
    const seq = ++_appSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;
      populateAppTrans([]);
      setField('appTrans', false);
      await maybeAutoRecalcRoute();
      return;
    }
    const appTrArray = await fetchApproachTransitionDenominations(icaoEl.value, el.value);
    if (seq !== _appSeq) return;
    populateAppTrans(appTrArray);
    setField('appTrans', appTrArray.length > 0);
    await maybeAutoRecalcRoute();
  });
}

// SID / STAR / Approach transition: no data request; only the
// route is recalculated (without re-centering the map).
function setTransitionListeners() {
  ['sidTrans', 'starTrans', 'appTrans'].forEach(function (id) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('change', async () => {
      if (el.value === '__clear__') el.selectedIndex = 0;
      await maybeAutoRecalcRoute();
    });
  });
}

// Type and Path: no data request; the route is simply
// recalculated (if already calculated and using the same ICAO
// codes), without re-centering.
function setRouteOptionListeners() {
  ['flightType', 'flightPath'].forEach(function (id) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('change', async () => {
      await maybeAutoRecalcRoute();
    });
  });
}

// Builds the popup HTML for an airport (PORT) point.
// Accepts both the PORT waypoint point and the /ports/{icao} response.
function buildPortPopupHtml(point) {
  const portId = point.id != null ? point.id : point.icao;
  let radioArr = point.radioStationList;
  let landRnwArr = point.landRnwList;
  let waterRnwArr = point.waterRnwlist;
  let helipadArr = point.helipadList;

  let radioText = '';
  let rnwText = '';
  let waterText = '';
  let heliText = '';

  if (radioArr != null && radioArr.length > 0) {
    radioText += '<hr>Radios:';
    for (let i = 0; i < radioArr.length; i++)
      radioText += `<br>&nbsp;${radioArr[i].denomination}: ${radioArr[i].frequency}`;
  }

  if (landRnwArr != null && landRnwArr.length > 0) {
    for (let i = 0; i < landRnwArr.length; i++) {
      let navAidArr = landRnwArr[i].navAidList;
      rnwText += `<hr>Designation: ${landRnwArr[i].designation}`;
      if (navAidArr != null) {
        rnwText += '<br>&nbsp;Nav aids:';
        for (let j = 0; j < navAidArr.length; j++) {
          if (navAidArr[j].navAidType === 'ILS_CAT_I' || navAidArr[j].navAidType === 'ILS_CAT_II' || navAidArr[j].navAidType === 'ILS_CAT_III') {
            rnwText += `<br>&nbsp;&nbsp;Type: ${navAidArr[j].navAidType}`;
            rnwText += `<br>&nbsp;&nbsp;&nbsp;Frequency: ${navAidArr[j].frequency}`;
            rnwText += `<br>&nbsp;&nbsp;&nbsp;Bearing: ${navAidArr[j].bearing.toFixed(0)}`;
            rnwText += `<br>&nbsp;&nbsp;&nbsp;Range: ${navAidArr[j].range}`;
          }
        }
      }
    }
  }

  if (waterRnwArr != null && waterRnwArr.length > 0) {
    for (let i = 0; i < waterRnwArr.length; i++) {
      waterText += `<hr>Designation: ${waterRnwArr[i].designation}`;
      waterText += `<br>&nbsp;Perimeter buoys: ${waterRnwArr[i].perimeterBuoys}`;
    }
  }

  if (helipadArr != null && helipadArr.length > 0) {
    for (let i = 0; i < helipadArr.length; i++) {
      heliText += `<hr>Designation: ${helipadArr[i].designation}`;
      heliText += `<br>&nbsp;True heading: ${helipadArr[i].trueHeading}`;
    }
  }

  return `<div><h1>${portId} (${point.portType})</h1><hr>Name: ${point.name}<br>Elevation: ${point.elevation}${radioText}${rnwText}${waterText}${heliText}</div>`;
}

// Fetches an airport via GET /ports/{icao}; returns null on failure.
async function fetchPortInfo(icao) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao));
    if (!response.ok) return null;
    return await response.json();
  } catch (err) {
    console.warn('[fetchPortInfo] Network error:', err.message);
    return null;
  }
}

let _printRouteSeq = 0;   // discards late airport responses after a redraw

// If the first/last waypoint of the route is not an airport, the
// departure/arrival airport (data.from / data.to) is fetched and
// drawn on the map with its icon and information popup.
async function addEndpointAirports(data, waypointArray, printSeq) {
  if (!waypointArray || waypointArray.length === 0) return;

  const endpoints = [
    { icao: data.from, wp: waypointArray[0] },
    { icao: data.to, wp: waypointArray[waypointArray.length - 1] }
  ];
  const done = new Set();

  for (const ep of endpoints) {
    const icao = ep.icao ? String(ep.icao).trim().toUpperCase() : '';
    if (!icao || done.has(icao)) continue;
    done.add(icao);
    if (ep.wp && ep.wp.point && ep.wp.point.mapPointType === 'PORT') continue;

    const port = await fetchPortInfo(icao);
    if (printSeq !== _printRouteSeq) return;   // map was redrawn in the meantime
    if (!port) continue;

    const c = port.coordinates;
    if (!c || c.latitude == null || c.longitude == null) continue;
    addCustomMarker(c.latitude, c.longitude, iconAirport(), [30, 30], buildPortPopupHtml(port));
  }
}

const READ_ONLY_WAYPOINT_TYPES = new Set([
  'SID_WAYPOINT',
  'SID_TRANSITION_WAYPOINT',
  'SID_RUNWAY_TRANSITION',
  'STAR_WAYPOINT',
  'STAR_TRANSITION_WAYPOINT',
  'STAR_RUNWAY_TRANSITION',
  'APPROACH_WAYPOINT',
  'APPROACH_TRANSITION_WAYPOINT',
  'PORT',
  'LANDING_ZONE_START',
  'LANDING_ZONE_END',
  'LANDING_ZONE_HELIPAD'
]);
const EDITABLE_WAYPOINT_TYPES = new Set(['CUSTOM_POINT', 'FIX', 'INTERSECTION', 'NAV_AID']);
let _selectedRouteWaypointIndex = null;
let _displayedFlightplanId = null;
let _waypointSearchSeq = 0;

function initWaypointEditor() {
  const toggle = document.getElementById('waypointToggle');
  const panel = document.getElementById('waypointPanel');
  const close = document.getElementById('waypointClose');
  const add = document.getElementById('waypointAdd');
  const remove = document.getElementById('waypointDelete');
  const backdrop = document.getElementById('waypointEditBackdrop');
  const editClose = document.getElementById('waypointEditClose');
  const cancel = document.getElementById('waypointEditCancel');
  const searchButton = document.getElementById('waypointSearchButton');
  const confirm = document.getElementById('waypointEditConfirm');
  const searchInput = document.getElementById('waypointSearchInput');
  if (!toggle || !panel || !close || !add || !remove || !backdrop) return;

  function setPanelOpen(open) {
    panel.hidden = !open;
    toggle.classList.toggle('active', open);
    toggle.setAttribute('aria-expanded', String(open));
  }

  const closeEdit = function () { backdrop.hidden = true; };
  toggle.addEventListener('click', function () { setPanelOpen(panel.hidden); });
  close.addEventListener('click', function () { setPanelOpen(false); toggle.focus(); });
  panel.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') { setPanelOpen(false); toggle.focus(); }
  });
  add.addEventListener('click', function () {
    if (_selectedRouteWaypointIndex == null) return;
    openWaypointEditor();
  });
  remove.addEventListener('click', deleteSelectedRouteWaypoint);
  const exportBtn = document.getElementById('waypointExport');
  if (exportBtn) exportBtn.addEventListener('click', exportWaypointTable);
  if (editClose) editClose.addEventListener('click', closeEdit);
  if (cancel) cancel.addEventListener('click', closeEdit);
  if (searchButton) searchButton.addEventListener('click', searchWaypointCandidates);
  if (confirm) confirm.addEventListener('click', addSelectedWaypoint);
  if (searchInput) searchInput.addEventListener('keydown', function (event) {
    if (event.key === 'Enter') {
      event.preventDefault();
      searchWaypointCandidates();
    }
  });
  const tableBody = document.getElementById('waypointTableBody');
  if (tableBody) tableBody.addEventListener('click', function (event) {
    const row = event.target.closest('tr[data-route-index]');
    if (!row) return;
    _selectedRouteWaypointIndex = Number(row.dataset.routeIndex);
    updateWaypointTableSelection();
  });
  if (tableBody) tableBody.addEventListener('keydown', function (event) {
    if (event.key !== 'Enter' && event.key !== ' ') return;
    const row = event.target.closest('tr[data-route-index]');
    if (!row) return;
    event.preventDefault();
    _selectedRouteWaypointIndex = Number(row.dataset.routeIndex);
    updateWaypointTableSelection();
  });
  backdrop.addEventListener('click', function (event) {
    if (event.target === backdrop) closeEdit();
  });
  backdrop.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') backdrop.hidden = true;
  });
  updateWaypointTableSelection();
}

function exportWaypointTable() {
  const table = document.getElementById('waypointTable');
  const exportBtn = document.getElementById('waypointExport');
  if (!table || !exportBtn || exportBtn.disabled) return;
  if (!window.jspdf || !window.jspdf.jsPDF) {
    showDialog('Unable to export PDF: PDF library unavailable.');
    return;
  }

  const route = globalData.routeIcao || {};
  const dep = route.dep || 'DEP';
  const arr = route.arr || 'ARR';

  // align: allineamento di intestazione e valori; widths in mm (totale 277)
  const columns = [
    { title: '#', width: 10, align: 'right' },
    { title: 'ID', width: 24, align: 'left', bold: true },
    { title: 'TYPE', width: 46, align: 'left' },
    { title: 'LATITUDE', width: 27, align: 'right' },
    { title: 'LONGITUDE', width: 27, align: 'right' },
    { title: 'ALTITUDE', width: 23, align: 'right' },
    { title: 'DISTANCE', width: 25, align: 'right' },
    { title: 'BEARING', width: 21, align: 'right' },
    { title: 'MAG. DECL.', width: 26, align: 'right' },
    { title: 'AIRWAY', width: 48, align: 'left' }
  ];

  const rows = [];
  table.querySelectorAll('tbody tr').forEach(function (row) {
    const values = Array.from(row.querySelectorAll('td'), function (cell) {
      return String(cell.textContent || '').replace(/\s+/g, ' ').trim();
    });
    if (values.length === columns.length) rows.push(values);
  });
  if (rows.length === 0) return;

  const { jsPDF } = window.jspdf;
  const doc = new jsPDF({ orientation: 'landscape', unit: 'mm', format: 'a4', compress: true });

  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const margin = 10;
  const right = pageWidth - margin;
  const padding = 2;
  const fontSize = 8.5;
  const lineHeight = 3.6;
  const bottomLimit = pageHeight - 14;
  const generated = new Date().toLocaleString();

  // Solo linee e testo nero: nessun riempimento, lo sfondo resta il bianco del foglio
  function rule(y, weight, gray) {
    doc.setDrawColor(gray);
    doc.setLineWidth(weight);
    doc.line(margin, y, right, y);
  }

  function drawCells(cells, y, isHeader) {
    let x = margin;
    columns.forEach(function (column, index) {
      doc.setFont('helvetica', isHeader || column.bold ? 'bold' : 'normal');
      doc.setFontSize(isHeader ? 7.5 : fontSize);
      const textX = column.align === 'right' ? x + column.width - padding : x + padding;
      doc.text(cells[index], textX, y, { align: column.align });
      x += column.width;
    });
  }

  // Intestazione di pagina e della tabella; restituisce la y della prima riga
  function drawPageHeader() {
    doc.setTextColor(0);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(18);
    doc.text(`${dep} \u2013 ${arr}`, margin, 16);

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.text('Waypoint table', margin, 22);
    doc.text(`${rows.length} ${rows.length === 1 ? 'point' : 'points'}`, right, 16, { align: 'right' });
    doc.text(`Generated: ${generated}`, right, 22, { align: 'right' });

    rule(26, 0.6, 0);
    drawCells(columns.map(function (c) { return c.title; }), 31, true);
    rule(33.5, 0.3, 0);
    return 33.5;
  }

  let y = drawPageHeader();

  rows.forEach(function (row) {
    // I valori lunghi vanno a capo invece di essere troncati
    const cells = row.map(function (value, index) {
      doc.setFont('helvetica', columns[index].bold ? 'bold' : 'normal');
      doc.setFontSize(fontSize);
      return doc.splitTextToSize(value, columns[index].width - padding * 2);
    });
    const lines = Math.max.apply(null, cells.map(function (c) { return c.length; }));
    const height = 3.4 + lines * lineHeight;

    if (y + height > bottomLimit) {
      doc.addPage();
      y = drawPageHeader();
    }

    drawCells(cells, y + 4.7, false);
    y += height;
    rule(y, 0.15, 190);
  });

  // Numerazione finale, quando il totale delle pagine è noto
  const pageCount = doc.getNumberOfPages();
  for (let page = 1; page <= pageCount; page++) {
    doc.setPage(page);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(0);
    doc.text(`FlightMap  |  ${dep} \u2013 ${arr}`, margin, pageHeight - 7);
    doc.text(`Page ${page} of ${pageCount}`, right, pageHeight - 7, { align: 'right' });
  }

  doc.save(`waypoints_${dep}_${arr}.pdf`);
}

function getRouteWaypointPoint(waypoint) {
  return waypoint && waypoint.point ? waypoint.point : null;
}

function isEditableWaypoint(point) {
  return !!point
    && EDITABLE_WAYPOINT_TYPES.has(point.mapPointType)
    && !READ_ONLY_WAYPOINT_TYPES.has(point.mapPointType);
}

function updateWaypointTableSelection() {
  const add = document.getElementById('waypointAdd');
  const remove = document.getElementById('waypointDelete');
  const routePoints = globalData.flightplan && globalData.flightplan.routeWaypoints
    ? globalData.flightplan.routeWaypoints
    : [];
  const selected = _selectedRouteWaypointIndex == null
    ? null
    : getRouteWaypointPoint(routePoints[_selectedRouteWaypointIndex]);
  const enabled = isEditableWaypoint(selected);
  if (add) add.disabled = !enabled;
  if (remove) remove.disabled = !enabled;
  document.querySelectorAll('#waypointTableBody tr[data-route-index]').forEach(function (row) {
    const selectedRow = Number(row.dataset.routeIndex) === _selectedRouteWaypointIndex;
    row.classList.toggle('selected', selectedRow);
    row.setAttribute('aria-selected', String(selectedRow));
  });
}

function formatWaypointNumber(value, digits) {
  const number = Number(value);
  return value == null || value === '' || !isFinite(number)
    ? '\u2014'
    : number.toFixed(digits);
}

function renderWaypointTable(data) {
  const body = document.getElementById('waypointTableBody');
  const count = document.getElementById('waypointCount');
  const empty = document.getElementById('waypointEmpty');
  if (!body || !data) return;

  const depWaypoints = data.depWaypoints || [];
  const routeWaypoints = data.routeWaypoints || [];
  const arrWaypoints = data.arrWaypoints || [];
  const allWaypoints = depWaypoints.map(function (wp) { return { wp: wp }; })
    .concat(routeWaypoints.map(function (wp, index) { return { wp: wp, routeIndex: index }; }))
    .concat(arrWaypoints.map(function (wp) { return { wp: wp }; }));
  body.replaceChildren();

  allWaypoints.forEach(function (entry, index) {
    const wp = entry.wp || {};
    const point = wp.point || {};
    const coordinates = point.coordinates || {};
    const row = document.createElement('tr');
    if (entry.routeIndex != null && isEditableWaypoint(point)) {
      row.dataset.routeIndex = entry.routeIndex;
      row.tabIndex = 0;
      row.setAttribute('aria-selected', String(entry.routeIndex === _selectedRouteWaypointIndex));
    } else {
      row.classList.add('read-only');
      row.title = 'This waypoint is read-only.';
    }

    const type = point.navAidType
      ? `${point.mapPointType || 'WAYPOINT'} / ${point.navAidType}`
      : (point.mapPointType || 'WAYPOINT');
    const values = [
      index + 1,
      point.id == null ? '\u2014' : point.id,
      type,
      formatWaypointNumber(coordinates.latitude, 5),
      formatWaypointNumber(coordinates.longitude, 5),
      wp.altitude == null ? '\u2014' : wp.altitude,
      wp.distance == null ? '\u2014' : `${formatWaypointNumber(wp.distance, 2)} NM`,
      wp.bearing == null ? '\u2014' : `${formatWaypointNumber(wp.bearing, 1)}\u00B0`,
      wp.magneticDeclination == null ? '\u2014' : `${formatWaypointNumber(wp.magneticDeclination, 2)}\u00B0`,
      wp.airway || '\u2014'
    ];
    values.forEach(function (value) {
      const cell = document.createElement('td');
      cell.textContent = String(value);
      row.appendChild(cell);
    });
    body.appendChild(row);
  });

  if (count) count.textContent = `${allWaypoints.length} ${allWaypoints.length === 1 ? 'point' : 'points'}`;
  if (empty) empty.classList.toggle('visible', allWaypoints.length === 0);
  const exportBtn = document.getElementById('waypointExport');
  if (exportBtn) exportBtn.disabled = allWaypoints.length === 0;
  updateWaypointTableSelection();
}

function openWaypointEditor() {
  const backdrop = document.getElementById('waypointEditBackdrop');
  const input = document.getElementById('waypointSearchInput');
  const candidates = document.getElementById('waypointCandidates');
  const confirm = document.getElementById('waypointEditConfirm');
  if (!backdrop || !input || !candidates || !confirm) return;
  input.value = '';
  candidates.replaceChildren();
  confirm.disabled = true;
  confirm._selectedPoint = null;
  setWaypointEditorMessage('', false);
  backdrop.hidden = false;
  input.focus();
}

function setWaypointEditorMessage(message, isError) {
  let element = document.getElementById('waypointEditMessage');
  const candidates = document.getElementById('waypointCandidates');
  if (!candidates) return;
  if (!element) {
    element = document.createElement('div');
    element.id = 'waypointEditMessage';
    element.className = 'waypoint-edit-message';
    candidates.insertAdjacentElement('beforebegin', element);
  }
  element.textContent = message;
  element.classList.toggle('error', !!isError);
  element.hidden = !message;
}

function parseCustomWaypointQuery(query) {
  const match = query.match(/^@ADD_CUSTOM:(.*)$/i);
  if (!match) return null;
  const parts = match[1].split(',').map(function (part) { return part.trim(); });
  if (parts.length !== 2 && parts.length !== 3) return { error: true };

  const id = parts.length === 3 ? (parts[0] || 'CUSTOM') : 'CUSTOM';
  const latText = parts.length === 3 ? parts[1] : parts[0];
  const lonText = parts.length === 3 ? parts[2] : parts[1];
  if (!latText || !lonText) return { error: true };
  const latitude = Number(latText);
  const longitude = Number(lonText);
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)
      || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
    return { error: true };
  }
  return {
    id: id,
    coordinates: { latitude: latitude, longitude: longitude },
    mapPointType: 'CUSTOM_POINT'
  };
}

function normalizeWaypointCandidate(point) {
  if (!point || point.icao) return null;
  const coordinates = point.coordinates;
  const normalized = {
    id: point.id,
    name: point.name || '',
    coordinates: coordinates,
    mapPointType: point.mapPointType,
    navAidType: point.navAidType || null
  };
  return isEditableWaypoint(normalized) && coordinates
    && Number.isFinite(Number(coordinates.latitude))
    && Number.isFinite(Number(coordinates.longitude))
    ? normalized
    : null;
}

function selectWaypointCandidate(candidate, button) {
  const confirm = document.getElementById('waypointEditConfirm');
  document.querySelectorAll('.waypoint-candidate').forEach(function (item) {
    item.classList.toggle('selected', item === button);
    item.setAttribute('aria-selected', String(item === button));
  });
  if (!confirm) return;
  confirm._selectedPoint = candidate;
  confirm.disabled = false;
}

function renderWaypointCandidates(points) {
  const container = document.getElementById('waypointCandidates');
  const confirm = document.getElementById('waypointEditConfirm');
  if (!container || !confirm) return;
  container.replaceChildren();
  confirm._selectedPoint = null;
  confirm.disabled = true;

  const candidates = points.map(normalizeWaypointCandidate).filter(Boolean);
  if (candidates.length === 0) {
    setWaypointEditorMessage('No editable MapPoints found.', false);
    return;
  }
  setWaypointEditorMessage('', false);

  candidates.forEach(function (candidate, index) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'waypoint-candidate';
    button.setAttribute('role', 'option');
    const coords = candidate.coordinates;
    const detail = [
      candidate.id,
      candidate.name,
      candidate.mapPointType,
      candidate.navAidType,
      `${Number(coords.latitude).toFixed(4)}, ${Number(coords.longitude).toFixed(4)}`
    ].filter(Boolean);
    button.textContent = detail.join(' · ');
    button.addEventListener('click', function () {
      selectWaypointCandidate(candidate, button);
    });
    container.appendChild(button);
    if (candidates.length === 1) {
      selectWaypointCandidate(candidate, button);
    }
  });
  if (candidates.length > 1)
    setWaypointEditorMessage('Select the point to insert from the search results.', false);
}

async function searchWaypointCandidates() {
  const input = document.getElementById('waypointSearchInput');
  const searchButton = document.getElementById('waypointSearchButton');
  if (!input || !searchButton) return;
  const candidates = document.getElementById('waypointCandidates');
  const confirm = document.getElementById('waypointEditConfirm');
  if (candidates) candidates.replaceChildren();
  if (confirm) {
    confirm._selectedPoint = null;
    confirm.disabled = true;
  }
  const searchSeq = ++_waypointSearchSeq;
  setWaypointEditorMessage('', false);
  const query = input.value.trim();
  if (!query) {
    setWaypointEditorMessage('Enter an ID, name, or custom point.', true);
    return;
  }

  const isCustomQuery = query.toUpperCase().startsWith('@ADD_CUSTOM');
  const customPoint = parseCustomWaypointQuery(query);
  if (isCustomQuery) {
    if (!customPoint || customPoint.error) {
      setWaypointEditorMessage('Invalid custom point. Use @ADD_CUSTOM:id,lat,lon or @ADD_CUSTOM:lat,lon with valid coordinates.', true);
      return;
    }
    renderWaypointCandidates([customPoint]);
    return;
  }

  searchButton.disabled = true;
  setWaypointEditorMessage('Searching MapPoints...', false);
  const result = await apiFetch('/points?query=' + encodeURIComponent(query));
  if (searchSeq !== _waypointSearchSeq) return;
  searchButton.disabled = false;
  if (result.status === 0) {
    console.error('[searchWaypointCandidates] Network error:', result.error);
    setWaypointEditorMessage('MapPoint search failed because the API is unreachable.', true);
    return;
  }
  if (!result.ok && result.status !== 204) {
    console.error('[searchWaypointCandidates] HTTP error:', result.status);
    setWaypointEditorMessage('MapPoint search failed.', true);
    return;
  }
  renderWaypointCandidates(result.status === 204 || !Array.isArray(result.data) ? [] : result.data);
}

function serializeRoutePoint(waypoint) {
  const point = getRouteWaypointPoint(waypoint);
  return {
    id: point.id,
    coordinates: {
      latitude: point.coordinates.latitude,
      longitude: point.coordinates.longitude
    },
    mapPointType: point.mapPointType,
    navAidType: point.navAidType || null
  };
}

async function deleteSelectedRouteWaypoint() {
  if (_selectedRouteWaypointIndex == null || !globalData.flightplan) return;
  const routePoints = globalData.flightplan.routeWaypoints || [];
  const selected = getRouteWaypointPoint(routePoints[_selectedRouteWaypointIndex]);
  if (!isEditableWaypoint(selected)) return;
  const updated = routePoints
    .filter(function (_, index) { return index !== _selectedRouteWaypointIndex; })
    .map(serializeRoutePoint);
  await submitRouteWaypointEdit(updated);
}

async function addSelectedWaypoint() {
  const confirm = document.getElementById('waypointEditConfirm');
  const backdrop = document.getElementById('waypointEditBackdrop');
  if (!confirm || !confirm._selectedPoint || _selectedRouteWaypointIndex == null || !globalData.flightplan) return;

  const routePoints = (globalData.flightplan.routeWaypoints || []).map(serializeRoutePoint);
  const selected = getRouteWaypointPoint(globalData.flightplan.routeWaypoints[_selectedRouteWaypointIndex]);
  if (!isEditableWaypoint(selected)) return;
  const point = confirm._selectedPoint;
  routePoints.splice(_selectedRouteWaypointIndex + 1, 0, {
    id: point.id || 'CUSTOM',
    coordinates: point.coordinates,
    mapPointType: point.mapPointType,
    navAidType: point.navAidType || null
  });
  if (await submitRouteWaypointEdit(routePoints) && backdrop) backdrop.hidden = true;
}

async function submitRouteWaypointEdit(routePoints) {
  if (!globalData.flightplan || !Array.isArray(routePoints)) return false;
  const planId = globalData.flightplan.planId;
  setFields(['waypointAdd', 'waypointDelete', 'waypointEditConfirm', 'waypointSearchButton'], false);
  try {
    const response = await fetch(API_BASE + '/nav/edit', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify({ planId: planId, routePoints: routePoints })
    });
    if (!response.ok) {
      console.error('[submitRouteWaypointEdit] HTTP error:', response.status);
      showDialog(response.status === 404
        ? 'This flight plan is no longer available. Calculate the route again.'
        : 'Unable to update the flight plan. Check the selected waypoint and try again.');
      return false;
    }

    const updatedFlightplan = await response.json();
    globalData.flightplan = updatedFlightplan;
    _selectedRouteWaypointIndex = null;
    clearFuelBreakdown();
    renderCruiseEstTime(updatedFlightplan.estTime);
    printRoute(updatedFlightplan, { keepView: true });
    renderRouteLength(updatedFlightplan.length);
    log('Flight plan updated.');
    return true;
  } catch (error) {
    console.error('[submitRouteWaypointEdit] Request failed:', error);
    showDialog('Network error while updating the flight plan.');
    return false;
  } finally {
    const confirm = document.getElementById('waypointEditConfirm');
    const searchButton = document.getElementById('waypointSearchButton');
    if (confirm) confirm.disabled = !confirm._selectedPoint;
    if (searchButton) searchButton.disabled = false;
    updateWaypointTableSelection();
  }
}

// options.keepView = true → does not reset the map's center and zoom
function printRoute(data, options) {
  const printSeq = ++_printRouteSeq;
  if (data.planId != null && data.planId !== _displayedFlightplanId) {
    _selectedRouteWaypointIndex = null;
    _displayedFlightplanId = data.planId;
  }
  const waypointArray = data.waypoints || Array.prototype.concat(
    data.depWaypoints || [],
    data.routeWaypoints || [],
    data.arrWaypoints || []
  );
  renderWaypointTable(data);
  const coordsArray = new Array();
  var point;
  var pointType = null;
  var coords = null;
  var icon = null;
  var text = null;

  resetMap({ view: !(options && options.keepView) });

  for (const wp of waypointArray) {
    point = wp.point;
    pointType = wp.point.mapPointType;
    coords = [point.coordinates.latitude, point.coordinates.longitude];

    switch (pointType) {
      case "CUSTOM_POINT":
        icon = iconWaypoint();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "FIX":
        icon = iconFix();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "LANDING_ZONE_START":
        icon = iconRunwayStart();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "LANDING_ZONE_END":
        icon = iconRunwayEnd();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "LANDING_ZONE_HELIPAD":
        icon = iconHelipad();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "INTERSECTION":
        icon = iconIntersection();
        text = `<div><h1>${point.id} (${point.mapPointType})</h1></div>`;
        break;

      case "NAV_AID":
        switch (wp.point.navAidType) {
          case "LDA":
            icon = iconLda();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "SDF":
            icon = iconSdf();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "DME":
            icon = iconDme();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "NDB":
            icon = iconNdb();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "NDB_DME":
            icon = iconNdbDme();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "VOR":
            icon = iconVor();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<br>Mag. variation: ${point.magneticVariation}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "VOR_DME":
            icon = iconVorNdb();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<br>Mag. variation: ${point.magneticVariation}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          case "VORTAC":
            icon = iconVortac();
            text = `<div><h1>${point.id} (${point.navAidType})</h1><hr><p>Name: ${point.name}<br>Frequency: ${point.frequency}<br>Range: ${point.range}<br>Mag. variation: ${point.magneticVariation}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>By airway: ${wp.airway}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
            break;
          default:
            icon = iconWaypoint();
            text = `<div><h1>${point.id}</h1></div>`;
        }
        break;

      case "PORT":
        text = buildPortPopupHtml(point);
        icon = iconAirport();
        break;

      case "SID_WAYPOINT":
      case "SID_TRANSITION_WAYPOINT":
      case "SID_RUNWAY_TRANSITION":
        icon = iconSidWaypoint();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude restriction: ${wp.altitudeRestriction}<br>Restriction type: ${wp.restrictionType}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "STAR_WAYPOINT":
      case "STAR_TRANSITION_WAYPOINT":
      case "STAR_RUNWAY_TRANSITION":
        icon = iconStarWaypoint();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude restriction: ${wp.altitudeRestriction}<br>Restriction type: ${wp.restrictionType}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      case "APPROACH_WAYPOINT":
      case "APPROACH_TRANSITION_WAYPOINT":
        icon = iconApproachWaypoint();
        text = `<div><h1>${point.id} (${pointType})</h1><hr><p>Altitude restriction: ${wp.altitudeRestriction}<br>Restriction type: ${wp.restrictionType}<hr>Altitude: ${wp.altitude}<br>Bearing: ${wp.bearing}<br>Distance: ${wp.distance.toFixed(2)}<br>Mag. declination: ${wp.magneticDeclination}<br>Latitude: ${coords[0]}<br>Longitude: ${coords[1]}</p></div>`;
        break;

      default:
        icon = iconWaypoint();
        text = `<div><h1>${point.id} (${point.mapPointType})</h1></div>`;
    }

    addCustomMarker(coords[0], coords[1], icon, [30, 30], text);
    coordsArray.push(coords);
  }

  addPolyline(coordsArray);
  addEndpointAirports(data, waypointArray, printSeq);
}

async function setPlaneComboBox() {
  try {
    const response = await fetch(API_BASE + '/planes');
    if (response.ok) {
      const data = await response.json();
      populatePlane(data);
      log(MSG.LOG_COMBO_LOAD_OK('Plane'));
    } else {
      log(MSG.LOG_COMBO_LOAD_FAIL('Plane'));
    }
  } catch (err) {
    console.warn('[setPlaneComboBox] Network error:', err.message);
    log(MSG.LOG_COMBO_LOAD_FAIL('Plane'));
  }
}

function clearRouteLength() {
  const box = document.getElementById('routeLengthResult');
  if (!box) return;
  box.replaceChildren();
  box.hidden = true;
}

function formatRouteLength(lengthNm) {
  const length = Number(lengthNm);
  if (!isFinite(length) || length < 0) return null;
  return `${length.toFixed(1)} NM`;
}

function renderRouteLength(lengthNm) {
  const box = document.getElementById('routeLengthResult');
  if (!box) return;

  const formattedLength = formatRouteLength(lengthNm);
  if (!formattedLength) {
    clearRouteLength();
    return;
  }

  box.replaceChildren(
    _mk('span', 'route-length-label', 'ROUTE LENGTH'),
    _mk('span', 'route-length-value', formattedLength)
  );
  box.hidden = false;
}

function clearCruiseEstTime() {
  const box = document.getElementById('estTimeResult');
  if (!box) return;
  box.replaceChildren();
  box.hidden = true;
}

function formatEstTime(estTimeHours) {
  const hoursValue = Number(estTimeHours);
  if (!isFinite(hoursValue) || hoursValue < 0) return null;

  let totalMinutes = Math.round(hoursValue * 60);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;

  return `${String(hours).padStart(2, '0')}:`
    + String(minutes).padStart(2, '0');
}

function renderCruiseEstTime(estTimeHours) {
  const box = document.getElementById('estTimeResult');
  if (!box) return;

  const formattedTime = formatEstTime(estTimeHours);
  if (!formattedTime) {
    clearCruiseEstTime();
    return;
  }

  box.replaceChildren(
    _mk('span', 'est-time-label', 'EST. TIME'),
    _mk('span', 'est-time-value', formattedTime)
  );
  box.hidden = false;
}

// ══════════════════════════════════════════════════════════════
//  FUEL BREAKDOWN
//
//  Receives the FuelDataDTO JSON (values ​​in lbs, as in the
//  log): taxi, climb, cruise, descend, contingency, reserve,
//  total.
//  Each entry displays the value in both lbs and kg, along with
//  a bar proportional to the total.
//  This section appears below the CALCULATE FUEL area
//  (#fuelResult) and is cleared whenever the data becomes
//  obsolete (e.g., due to a new route, a new cruise profile, a
//  new calculation, or an error).
// ══════════════════════════════════════════════════════════════

const LB_TO_KG = 0.453592;

const FUEL_ROWS = [
  { key: 'taxi', label: 'TAXI' },
  { key: 'climb', label: 'CLIMB' },
  { key: 'cruise', label: 'CRUISE' },
  { key: 'descend', label: 'DESCEND' },
  { key: 'contingency', label: 'CONTINGENCY', reserve: true },
  { key: 'reserve', label: 'RESERVE', reserve: true },
];

function clearFuelBreakdown() {
  const box = document.getElementById('fuelResult');
  if (!box) return;
  box.replaceChildren();
  box.hidden = true;
}

function _fuelNum(v) {
  const n = Number(v);
  return (v == null || v === '' || !isFinite(n)) ? null : n;
}

function _fuelValueEl(lbs) {
  const el = _mk('span', 'fuel-value');
  if (lbs == null) { el.textContent = '—'; return el; }
  el.appendChild(document.createTextNode(Math.round(lbs) + ' lbs '));
  el.appendChild(_mk('small', null, '· ' + Math.round(lbs * LB_TO_KG) + ' kg'));
  return el;
}

function renderFuelBreakdown(data) {
  const box = document.getElementById('fuelResult');
  if (!box || !data || typeof data !== 'object') return;
  box.replaceChildren();

  const parts = FUEL_ROWS.map(function (r) { return _fuelNum(data[r.key]); });
  let total = _fuelNum(data.total);
  if (total == null) {                       // fallback: sum of the items present
    total = parts.reduce(function (a, v) { return a + (v || 0); }, 0);
  }

  FUEL_ROWS.forEach(function (r, i) {
    const val = parts[i];
    const row = _mk('div', 'fuel-row' + (r.reserve ? ' reserve' : ''));
    const top = _mk('div', 'fuel-row-top');
    top.appendChild(_mk('span', 'fuel-label', r.label));
    top.appendChild(_fuelValueEl(val));
    row.appendChild(top);

    const bar = _mk('div', 'fuel-bar');
    const fill = _mk('div', 'fuel-bar-fill');
    const pct = (val != null && total > 0) ? Math.min(100, Math.max(0, val / total * 100)) : 0;
    fill.style.width = pct.toFixed(1) + '%';
    bar.appendChild(fill);
    row.appendChild(bar);
    box.appendChild(row);
  });

  const tot = _mk('div', 'fuel-row-top fuel-total');
  tot.appendChild(_mk('span', 'fuel-label', 'TOTAL'));
  tot.appendChild(_fuelValueEl(total));
  box.appendChild(tot);

  box.hidden = false;
}

// ══════════════════════════════════════════════════════════════
//  METAR WIDGET
//
//  Button in the topbar (#metarToggle) that opens/closes the
//  floating panel #metarPanel.
//  Request: GET /utils/metar?ICAO=XXXX (API_BASE + endpoint)
//
//  The backend returns JSON from the AviationWeather API
//  (https://aviationweather.gov/data/api/): typically an array
//  containing a single object. Fields used: icaoId, name,
//  fltCat, obsTime (epoch s), wdir, wspd, wgst, visib, cloud
//  [{cover,base}], cover, vertVis, temp, dewp, altim (hPa),
//  wxString, rawOb.
//  All values ​​are treated as optional.
//  Remote content is inserted exclusively via textContent.
// ══════════════════════════════════════════════════════════════

let _metarReqId = 0;

function initMetarWidget() {
  const toggle = document.getElementById('metarToggle');
  const panel = document.getElementById('metarPanel');
  const closeBtn = document.getElementById('metarClose');
  const input = document.getElementById('metarIcao');
  const searchBtn = document.getElementById('metarSearch');
  if (!toggle || !panel || !closeBtn || !input || !searchBtn) return;

  function setOpen(open) {
    panel.hidden = !open;
    toggle.classList.toggle('active', open);
    toggle.setAttribute('aria-expanded', String(open));
    if (open) input.focus();
  }

  toggle.addEventListener('click', function () { setOpen(panel.hidden); });
  closeBtn.addEventListener('click', function () { setOpen(false); toggle.focus(); });
  panel.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') { setOpen(false); toggle.focus(); }
  });

  input.addEventListener('input', function () {
    input.value = input.value.toUpperCase().replace(/[^A-Z0-9]/g, '');
    searchBtn.disabled = input.value.length !== 4;
  });
  input.addEventListener('keydown', function (e) {
    if (e.key === 'Enter' && !searchBtn.disabled) {
      e.preventDefault();
      searchMetar();
    }
  });
  searchBtn.addEventListener('click', searchMetar);
}

async function searchMetar() {
  const input = document.getElementById('metarIcao');
  const searchBtn = document.getElementById('metarSearch');
  const icao = input.value.trim().toUpperCase();
  if (icao.length !== 4) return;

  const reqId = ++_metarReqId;   // discard results from outdated searches
  searchBtn.disabled = true;
  _metarShowMessage(MSG.METAR_LOADING, 'info');
  log(MSG.LOG_METAR_START(icao));

  const res = await apiFetch('/utils/metar?ICAO=' + encodeURIComponent(icao));
  if (reqId !== _metarReqId) return;
  searchBtn.disabled = input.value.length !== 4;

  if (res.status === 0) {
    _metarShowMessage(MSG.METAR_NET_ERROR, 'error');
    log(MSG.LOG_METAR_NET_ERROR(icao));
    return;
  }
  if (res.status === 204 || res.status === 404) {
    _metarShowMessage(MSG.METAR_NOT_FOUND(icao), 'warn');
    log(MSG.LOG_METAR_NOT_FOUND(icao));
    return;
  }
  if (!res.ok) {
    _metarShowMessage(MSG.METAR_SERVER_ERROR(res.status), 'error');
    log(MSG.LOG_METAR_SERVER_ERROR(icao, res.status));
    return;
  }

  let data = res.data;
  if (typeof data === 'string') {
    try { data = data.trim() ? JSON.parse(data) : null; } catch (e) { data = null; }
  }
  const obs = Array.isArray(data) ? data[0] : data;
  if (!obs || typeof obs !== 'object' || (obs.rawOb == null && obs.temp == null && obs.wspd == null)) {
    _metarShowMessage(MSG.METAR_NOT_FOUND(icao), 'warn');
    log(MSG.LOG_METAR_NOT_FOUND(icao));
    return;
  }

  _metarRender(obs, icao);
  log(MSG.LOG_METAR_OK(icao));
}

// ── Rendering ────────────────────────────────────────────────

function _mk(tag, cls, text) {
  const el = document.createElement(tag);
  if (cls) el.className = cls;
  if (text != null) el.textContent = text;
  return el;
}

function _metarShowMessage(text, kind) {
  const box = document.getElementById('metarResult');
  box.replaceChildren(_mk('div', 'metar-msg metar-msg-' + kind, text));
}

function _metarRender(o, fallbackIcao) {
  const box = document.getElementById('metarResult');
  box.replaceChildren();

  // Header: ICAO + name + flight category
  const head = _mk('div', 'metar-head');
  const title = _mk('div', 'metar-title');
  title.appendChild(_mk('span', 'metar-icao', o.icaoId || fallbackIcao));
  if (o.name) title.appendChild(_mk('span', 'metar-name', o.name));
  head.appendChild(title);

  const cat = o.fltCat ? String(o.fltCat).toUpperCase() : '';
  if (['VFR', 'MVFR', 'IFR', 'LIFR'].indexOf(cat) !== -1) {
    head.appendChild(_mk('span', 'metar-cat metar-cat-' + cat.toLowerCase(), cat));
  }
  box.appendChild(head);

  // Data grid
  const grid = _mk('div', 'metar-grid');
  function cell(label, lines, wide) {
    const c = _mk('div', 'metar-cell' + (wide ? ' wide' : ''));
    c.appendChild(_mk('div', 'metar-label', label));
    (Array.isArray(lines) ? lines : [lines]).forEach(function (l) {
      c.appendChild(_mk('div', 'metar-value', l));
    });
    grid.appendChild(c);
  }

  cell('WIND', _metarWind(o));
  cell('VISIBILITY', _metarVis(o.visib));
  cell('TEMP / DEW', _metarTemp(o));
  cell('QNH', _metarQnh(o.altim));
  cell('CLOUDS', _metarClouds(o), true);
  if (o.wxString) cell('WEATHER', String(o.wxString), true);
  box.appendChild(grid);

  // Orario osservazione
  const time = _metarTime(o);
  if (time) box.appendChild(_mk('div', 'metar-time', time));

  // METAR grezzo
  if (o.rawOb) box.appendChild(_mk('div', 'metar-raw', String(o.rawOb)));
}

// ── Formatters ───────────────────────────────────────────────

function _metarWind(o) {
  if (o.wspd == null || o.wspd === '') return '—';
  const spd = Number(o.wspd);
  if (spd === 0) return 'CALM';
  let dir;
  if (String(o.wdir).toUpperCase() === 'VRB') dir = 'VRB';
  else if (o.wdir == null || isNaN(Number(o.wdir))) dir = '---°';
  else dir = String(Math.round(Number(o.wdir))).padStart(3, '0') + '°';
  let s = dir + ' / ' + spd + ' kt';
  if (Number(o.wgst) > 0) s += ' G' + Number(o.wgst);
  return s;
}

function _metarVis(v) {
  // AviationWeather: statute miles, string like "6+" when >= 6 SM
  if (v == null || v === '') return '—';
  const sm = parseFloat(v);
  if (isNaN(sm)) return String(v);
  const plus = String(v).indexOf('+') !== -1;
  if (plus && sm >= 6) return '≥ 10 km';
  const km = sm * 1.609344;
  return (plus ? '≥ ' : '') + sm + ' SM (' + (km >= 10 ? Math.round(km) : km.toFixed(1)) + ' km)';
}

function _metarTemp(o) {
  const fmt = function (v) { return (v == null || v === '' || isNaN(Number(v))) ? '—' : String(Math.round(Number(v))); };
  return fmt(o.temp) + ' / ' + fmt(o.dewp) + ' °C';
}

function _metarQnh(altim) {
  if (altim == null || altim === '' || isNaN(Number(altim))) return '—';
  const n = Number(altim);
  const hpa = n < 100 ? n * 33.8639 : n;     // defensive: if it reaches inHg
  const inhg = hpa / 33.8639;
  return Math.round(hpa) + ' hPa (' + inhg.toFixed(2) + ' inHg)';
}

function _metarClouds(o) {
  const lines = [];
  if (Array.isArray(o.clouds)) {
    o.clouds.forEach(function (c) {
      if (!c || !c.cover) return;
      lines.push(c.base != null ? c.cover + ' ' + c.base + ' ft' : String(c.cover));
    });
  }
  if (o.vertVis != null && o.vertVis !== '') lines.push('VV ' + o.vertVis + ' ft');
  if (!lines.length) lines.push(o.cover ? String(o.cover) : '—');
  return lines;
}

function _metarTime(o) {
  const t = Number(o.obsTime);
  if (!t) return '';
  const d = new Date(t * 1000);
  const hh = String(d.getUTCHours()).padStart(2, '0');
  const mm = String(d.getUTCMinutes()).padStart(2, '0');
  const mins = Math.max(0, Math.round((Date.now() / 1000 - t) / 60));
  const age = mins < 90 ? mins + ' min fa' : Math.round(mins / 60) + ' h fa';
  return 'OBS ' + hh + mm + 'Z · ' + age;
}

// ══════════════════════════════════════════════════════════════
//  BOOTSTRAP
// ══════════════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', async function () {
  initMap();
  initUI();
  initWaypointEditor();
  initMetarWidget();
  initComboKeyNav();
  await setFlightTypeComboBox();
  await setFlightPathComboBox();
  await setPlaneComboBox();
  setFields(['depIcao', 'arrIcao'], true);
  setDepartureLandingZoneListener();
  setSidListener();
  setArriveLandingZoneListener();
  setStarListener();
  setApproachListener();
  setTransitionListeners();
  setRouteOptionListeners();

  setField('btnCalculate', false);

  setStatus(MSG.STATUS_READY);
  log(MSG.LOG_INIT);
});

// ══════════════════════════════════════════════════════════════
//  AERONAUTICAL ICONS
//
//  Each function returns an inline SVG string that can be
//  passed directly to addCustomMarker() as the iconHtmlOrUrl
//  parameter.
//
//  Usage:
//    addCustomMarker(lat, lng, iconFix(), [28, 28], 'PODET');
//    addCustomMarker(lat, lng, iconVor('#534AB7'), [32, 32],
//    'VOR');
//
//  All functions accept an optional 'color' parameter (a CSS
//  color string). If omitted, the standard ICAO color is used.
//
//  Recommended size for addCustomMarker: [28, 28]
//  For airports: [32, 32]
// ══════════════════════════════════════════════════════════════

// ── Helper interno ─────────────────────────────────────────
function _svgWrap(content, size) {
  size = size || 28;
  return '<svg xmlns="http://www.w3.org/2000/svg"'
    + ' width="' + size + '" height="' + size + '"'
    + ' viewBox="-16 -16 32 32">'
    + content
    + '</svg>';
}

// ──────────────────────────────────────────────────────────────
//  FIX
//  Empty triangle, ICAO green.
//  Represents a reporting point (intersection fix).
// ──────────────────────────────────────────────────────────────
function iconFix(color) {
  color = color || '#1D9E75';
  return _svgWrap(
    '<polygon points="0,-13 11,8 -11,8"'
    + ' fill="none" stroke="' + color + '" stroke-width="2" stroke-linejoin="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  NDB  (Non-Directional Beacon)
//  Circle + central dot + antenna.
// ──────────────────────────────────────────────────────────────
function iconNdb(color) {
  color = color || '#185FA5';
  return _svgWrap(
    '<circle r="9" fill="none" stroke="' + color + '" stroke-width="1.8"/>'
    + '<circle r="3.5" fill="' + color + '"/>'
    + '<line x1="0" y1="-9" x2="0" y2="-14" stroke="' + color + '" stroke-width="1.8" stroke-linecap="round"/>'
    + '<line x1="-4" y1="-12" x2="4" y2="-12" stroke="' + color + '" stroke-width="1.2" stroke-linecap="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  NDB-DME
//  Square rotated 45° (DME) + circle + dot (NDB).
// ──────────────────────────────────────────────────────────────
function iconNdbDme(color) {
  color = color || '#185FA5';
  return _svgWrap(
    '<rect x="-12" y="-12" width="24" height="24"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"'
    + ' transform="rotate(45)"/>'
    + '<circle r="7" fill="none" stroke="' + color + '" stroke-width="1.5"/>'
    + '<circle r="3" fill="' + color + '"/>',
    30
  );
}

// ──────────────────────────────────────────────────────────────
//  LDA  (Localizer-type Directional Aid)
//  Triangle + solid rectangle at the base (directional arrow).
// ──────────────────────────────────────────────────────────────
function iconLda(color) {
  color = color || '#1D9E75';
  return _svgWrap(
    '<polygon points="0,-13 11,5 -11,5"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linejoin="round"/>'
    + '<rect x="-5" y="5" width="10" height="7" rx="1" fill="' + color + '"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  SDF  (Simplified Directional Facility)
//  Like LDA, but with a dashed outline.
// ──────────────────────────────────────────────────────────────
function iconSdf(color) {
  color = color || '#1D9E75';
  return _svgWrap(
    '<polygon points="0,-13 11,5 -11,5"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"'
    + ' stroke-dasharray="4 2" stroke-linejoin="round"/>'
    + '<rect x="-5" y="5" width="10" height="7" rx="1" fill="' + color + '"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  DME  (Distance Measuring Equipment)
//  Square rotated 45° (hollow diamond).
// ──────────────────────────────────────────────────────────────
function iconDme(color) {
  color = color || '#1D9E75';
  return _svgWrap(
    '<rect x="-10" y="-10" width="20" height="20"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"'
    + ' transform="rotate(45)"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  VOR  (VHF Omnidirectional Range)
//  Hexagon (stylized compass rose) + central dot.
// ──────────────────────────────────────────────────────────────
function iconVor(color) {
  color = color || '#534AB7';
  return _svgWrap(
    '<polygon points="0,-13 11,-6.5 11,6.5 0,13 -11,6.5 -11,-6.5"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linejoin="round"/>'
    + '<circle r="3.5" fill="' + color + '"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  VOR-NDB  (VOR co-located with NDB)
//  VOR hexagon + inner circle (NDB).
// ──────────────────────────────────────────────────────────────
function iconVorNdb(color) {
  color = color || '#534AB7';
  return _svgWrap(
    '<polygon points="0,-13 11,-6.5 11,6.5 0,13 -11,6.5 -11,-6.5"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linejoin="round"/>'
    + '<circle r="7" fill="none" stroke="' + color + '" stroke-width="1.5"/>'
    + '<circle r="3" fill="' + color + '"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  VORTAC  (VOR + TACAN)
//  VOR hexagon + solid inner triangle (TACAN).
// ──────────────────────────────────────────────────────────────
function iconVortac(color) {
  color = color || '#534AB7';
  return _svgWrap(
    '<polygon points="0,-13 11,-6.5 11,6.5 0,13 -11,6.5 -11,-6.5"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linejoin="round"/>'
    + '<polygon points="0,-7 6,4 -6,4" fill="' + color + '"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  SID WAYPOINT
//  Solid green triangle (Standard Instrument Departure).
// ──────────────────────────────────────────────────────────────
function iconSidWaypoint(color) {
  color = color || '#1D9E75';
  return _svgWrap(
    '<polygon points="0,-13 11,8 -11,8"'
    + ' fill="' + color + '" stroke="' + color + '" stroke-width="1" stroke-linejoin="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  STAR WAYPOINT
//  Inverted solid triangle, orange (Standard Arrival Route).
// ──────────────────────────────────────────────────────────────
function iconStarWaypoint(color) {
  color = color || '#D85A30';
  return _svgWrap(
    '<polygon points="0,13 11,-8 -11,-8"'
    + ' fill="' + color + '" stroke="' + color + '" stroke-width="1" stroke-linejoin="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  APPROACH WAYPOINT
//  Full-scale deflection (diamond), amber (Final Approach Fix
//  and similar).
// ──────────────────────────────────────────────────────────────
function iconApproachWaypoint(color) {
  color = color || '#BA7517';
  return _svgWrap(
    '<polygon points="0,-13 11,0 0,13 -11,0"'
    + ' fill="' + color + '" stroke="' + color + '" stroke-width="1" stroke-linejoin="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  GENERIC WAYPOINT
//  Empty, gray triangle.
// ──────────────────────────────────────────────────────────────
function iconWaypoint(color) {
  color = color || '#888780';
  return _svgWrap(
    '<polygon points="0,-13 11,8 -11,8"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linejoin="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  RUNWAY START
//  Rectangle with an upward-pointing arrow: indicates the
//  runway threshold.
// ──────────────────────────────────────────────────────────────
function iconRunwayStart(color) {
  color = color || '#185FA5';
  return _svgWrap(
    // rettangolo esterno
    '<rect x="-11" y="-11" width="22" height="22" rx="3"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"/>'
    // stelo verticale della freccia
    + '<line x1="0" y1="8" x2="0" y2="-4"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>'
    // punta sinistra
    + '<line x1="0" y1="-4" x2="-5" y2="2"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>'
    // punta destra
    + '<line x1="0" y1="-4" x2="5" y2="2"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  RUNWAY END
//  Rectangle with a downward-pointing arrow: indicates the
//  end of the runway (stopway / displaced threshold).
// ──────────────────────────────────────────────────────────────
function iconRunwayEnd(color) {
  color = color || '#185FA5';
  return _svgWrap(
    // rettangolo esterno
    '<rect x="-11" y="-11" width="22" height="22" rx="3"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"/>'
    // stelo verticale della freccia
    + '<line x1="0" y1="-8" x2="0" y2="4"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>'
    // punta sinistra
    + '<line x1="0" y1="4" x2="-5" y2="-2"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>'
    // punta destra
    + '<line x1="0" y1="4" x2="5" y2="-2"'
    + ' stroke="' + color + '" stroke-width="2.2" stroke-linecap="round"/>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  HELIPAD
//  Rectangle with the letter H inside, blue.
// ──────────────────────────────────────────────────────────────
function iconHelipad(color) {
  color = color || '#185FA5';
  return _svgWrap(
    '<rect x="-11" y="-11" width="22" height="22" rx="3"'
    + ' fill="none" stroke="' + color + '" stroke-width="1.8"/>'
    + '<text x="0" y="1" text-anchor="middle" dominant-baseline="central"'
    + ' font-size="13" font-weight="700"'
    + ' font-family="Arial,Helvetica,sans-serif"'
    + ' fill="' + color + '">H</text>',
    28
  );
}

// ──────────────────────────────────────────────────────────────
//  AIRWAY INTERSECTION
//  Five-pointed star, an ICAO convention for points where
//  multiple airways intersect.
//
//  variant: 'outline'  — empty star (default, ICAO standard)
//           'filled'   — full star
//           'cross'    — circle with an X inside
// ──────────────────────────────────────────────────────────────
function iconIntersection(color, variant) {
  color = color || '#D85A30';
  variant = variant || 'outline';

  var STAR = '0,-15 3.5,-5.5 14,-5.5 5.5,1.5 8.5,12 0,6 -8.5,12 -5.5,1.5 -14,-5.5 -3.5,-5.5';

  var inner;
  if (variant === 'filled') {
    inner = '<polygon points="' + STAR + '"'
      + ' fill="' + color + '" stroke="' + color + '"'
      + ' stroke-width="1" stroke-linejoin="round"/>';
  } else if (variant === 'cross') {
    inner = '<circle r="13" fill="none" stroke="' + color + '" stroke-width="1.8"/>'
      + '<line x1="-8" y1="-8" x2="8" y2="8"'
      + ' stroke="' + color + '" stroke-width="2" stroke-linecap="round"/>'
      + '<line x1="8" y1="-8" x2="-8" y2="8"'
      + ' stroke="' + color + '" stroke-width="2" stroke-linecap="round"/>';
  } else {
    inner = '<polygon points="' + STAR + '"'
      + ' fill="none" stroke="' + color + '"'
      + ' stroke-width="1.8" stroke-linejoin="round"/>';
  }
  return _svgWrap(inner, 30);
}

// ──────────────────────────────────────────────────────────────
//  AIRPORT
//  Circle with a cross representing runways, plus fainter
//  diagonal lines; red.
// ──────────────────────────────────────────────────────────────
function iconAirport(color) {
  color = color || '#A32D2D';
  return _svgWrap(
    '<circle r="13" fill="none" stroke="' + color + '" stroke-width="1.8"/>'
    + '<line x1="0" y1="-9" x2="0" y2="9"'
    + ' stroke="' + color + '" stroke-width="2.5" stroke-linecap="round"/>'
    + '<line x1="-9" y1="0" x2="9" y2="0"'
    + ' stroke="' + color + '" stroke-width="2.5" stroke-linecap="round"/>'
    + '<line x1="-6" y1="-6" x2="6" y2="6"'
    + ' stroke="' + color + '" stroke-width="1" stroke-linecap="round" opacity="0.45"/>'
    + '<line x1="6" y1="-6" x2="-6" y2="6"'
    + ' stroke="' + color + '" stroke-width="1" stroke-linecap="round" opacity="0.45"/>',
    32
  );
}