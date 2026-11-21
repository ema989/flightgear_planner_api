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
  routeIcao: null      // { dep, arr } usati nell'ultimo calcolo rotta riuscito
}

let _routeCalcSeq = 0;         // scarta risposte di calcoli superati
let _routeCalculator = null;   // assegnato in initUI(): calculateRoute()

// ══════════════════════════════════════════════════════════════
//  MESSAGGI — status bar e log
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

  // Log — inizializzazione
  LOG_INIT: 'FlightMap Navigation System inizializzato.',
  LOG_COMBO_LOAD_OK: (name) => `Combo "${name}" caricata.`,
  LOG_COMBO_LOAD_FAIL: (name) => `Impossibile caricare la combo "${name}".`,

  // Log — ICAO
  LOG_ICAO_CHECKING: (icao) => `Verifica ICAO: ${icao}...`,
  LOG_ICAO_VALID: (icao) => `ICAO ${icao} verificato.`,
  LOG_ICAO_INVALID: (icao) => `ICAO ${icao} non trovato nel database.`,
  LOG_ICAO_NET_ERROR: (icao) => `Errore di rete durante la verifica di ${icao}.`,
  LOG_LNDZONE_LOAD_OK: (icao) => `Landing zones caricate per ${icao}.`,
  LOG_LNDZONE_LOAD_FAIL: (icao) => `Nessuna landing zone trovata per ${icao}.`,

  // Log — rotta
  LOG_CALC_START: (dep, arr) => `Calcolo rotta: ${dep} → ${arr}`,
  LOG_CALC_AUTO: (dep, arr) => `Ricalcolo automatico rotta: ${dep} → ${arr}`,
  LOG_CALC_OK: (dep, arr, dist) => `Rotta ${dep} → ${arr} calcolata. Distanza totale: ${dist} nm.`,
  LOG_CALC_ERROR: 'Rotta non trovata.',
  LOG_CALC_NET_ERROR: 'Errore di rete durante il calcolo della rotta.',

  // Log — cruise profile
  LOG_CRUISE_START: (spd, alt, clb, dsc) =>
    `Cruise profile: speed=${spd} alt=${alt}`
    + (clb ? ` clb=${clb}` : '')
    + (dsc ? ` dsc=${dsc}` : ''),
  LOG_CRUISE_OK: 'Cruise profile applicato.',
  LOG_CRUISE_ERROR: 'Dati del cruise profile non validi.',
  LOG_CRUISE_NET_ERROR: 'Errore di rete durante l\'applicazione del cruise profile.',

  // Log — fuel
  LOG_FUEL_START: (plane) => `Calcolo carburante per: ${plane}`,
  LOG_FUEL_OK: (plane, fuel) => `Carburante calcolato per ${plane}: ${fuel} lbs (${(fuel * 0.453592).toFixed(2)} Kg).`,
  LOG_FUEL_NO_PLANE: 'Selezionare il tipo di aeromobile.',
  LOG_FUEL_NET_ERROR: 'Errore di rete durante il calcolo del carburante.',

  // METAR
  METAR_LOADING: 'Ricerca in corso...',
  METAR_NET_ERROR: 'Errore di rete: servizio non raggiungibile.',
  METAR_NOT_FOUND: (icao) => `Nessun METAR disponibile per ${icao}.`,
  METAR_SERVER_ERROR: (status) => `Errore del servizio (HTTP ${status}).`,
  LOG_METAR_START: (icao) => `Richiesta METAR: ${icao}`,
  LOG_METAR_OK: (icao) => `METAR ${icao} ricevuto.`,
  LOG_METAR_NOT_FOUND: (icao) => `Nessun METAR disponibile per ${icao}.`,
  LOG_METAR_NET_ERROR: (icao) => `Errore di rete durante la richiesta METAR per ${icao}.`,
  LOG_METAR_SERVER_ERROR: (icao, status) => `Errore HTTP ${status} nella richiesta METAR per ${icao}.`,
};

// ══════════════════════════════════════════════════════════════
//  CONFIGURAZIONE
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
// Le <select> native gestiscono già ↑/↓ con il focus.
// Questo blocco assicura che un click su una combo le dia
// immediatamente il focus per la navigazione da tastiera.
function initComboKeyNav() {
  document.querySelectorAll('select.field').forEach(function (sel) {
    sel.addEventListener('mousedown', function () {
      // Il focus viene dato automaticamente dal browser;
      // questo handler è un hook per future estensioni.
    });
    // Previene lo scroll della sidebar quando si usano le frecce
    // mentre una combo ha il focus.
    sel.addEventListener('keydown', function (e) {
      if (e.key === 'ArrowUp' || e.key === 'ArrowDown') {
        e.stopPropagation();
      }
    });
  });
}

// ══════════════════════════════════════════════════════════════
//  STATO MAPPA
// ══════════════════════════════════════════════════════════════

let map;
let currentTileLayer;

const layers = {
  markers: null,
  polylines: null,
  circles: null,
};

// ══════════════════════════════════════════════════════════════
//  STATO VALIDAZIONE ICAO
//  Flag booleani che tracciano se dep e arr sono stati
//  verificati con successo sull'endpoint /ports/{icao}.
//  btnCalculate è abilitato SOLO se entrambi sono true.
// ══════════════════════════════════════════════════════════════

let _depIcaoValid = false;
let _arrIcaoValid = false;

function _updateCalculateButton() {
  setField('btnCalculate', _depIcaoValid && _arrIcaoValid);
}

// ══════════════════════════════════════════════════════════════
//  INIZIALIZZAZIONE MAPPA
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
//  MAPPA — FUNZIONI PUBBLICHE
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
//  SIDEBAR — enable / disable granulare
// ══════════════════════════════════════════════════════════════

const SIDEBAR_FIELDS = [
  'depIcao', 'depLzone',
  'arrIcao', 'arrLzone',
  'flightType', 'flightPath',
  'sid', 'sidTrans',
  'star', 'starTrans',
  'approach', 'appTrans',
  'btnCalculate', 'btnSaveXml',
  'speed', 'altitude', 'clbRatio', 'dscRatio',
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
//  SIDEBAR — lettura / scrittura valori
// ══════════════════════════════════════════════════════════════

function getSidebarValue(id) { const el = document.getElementById(id); return el ? el.value : null; }
function setSidebarValue(id, val) { const el = document.getElementById(id); if (el) el.value = val; }
function clearSidebarValue(id) { setSidebarValue(id, ''); }

// ══════════════════════════════════════════════════════════════
//  COMBO BOX — popolamento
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
//  API — chiamate al backend Spring Boot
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
//  CAMPO ICAO
//
//  La verifica avviene tramite GET /ports/{icao}.
//  - HTTP 200  → ICAO valido
//  - HTTP 404  → ICAO non trovato → bordo rosso + tooltip
//  - altri errori / rete → nessun errore mostrato (fail silente)
//
//  btnCalculate si abilita SOLO quando ENTRAMBI i campi ICAO
//  sono stati verificati con esito positivo.
//  Se un campo torna sotto i 4 caratteri il flag viene azzerato
//  e btnCalculate si disabilita immediatamente.
// ══════════════════════════════════════════════════════════════

function initIcaoField(id, onComplete) {
  const el = document.getElementById(id);
  if (!el) { console.warn('[initIcaoField] non trovato: ' + id); return; }

  el.addEventListener('input', function () {
    const raw = el.value;
    const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '');

    // Correzione caratteri non validi
    if (el.value !== clean) {
      const pos = Math.max(0, el.selectionStart - (raw.length - clean.length));
      el.value = clean;
      try { el.setSelectionRange(pos, pos); } catch (_) { }
    }

    // Sotto i 4 caratteri: azzera errore e flag, disabilita Calculate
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

      // Disabilita Calculate se uno dei due flag è falso
      _updateCalculateButton();
      return;
    }

    // Al 4° carattere: verifica esistenza poi callback
    if (clean.length === 4) {
      checkIcaoExistence(clean, el);
      if (typeof onComplete === 'function') onComplete(clean);
    }
  });
}

// ── checkIcaoExistence ────────────────────────────────────────
//  GET /ports/{icao}
//  404  → errore ICAO non trovato
//  200  → ICAO valido
//  altro / rete → fail silente (non blocca l'utente)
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
      _setIcaoError(el, 'Codice ICAO "' + icao + '" non trovato nel database.');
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
    console.warn('[checkIcaoExistence] Errore di rete:', err.message);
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
//  Il tooltip viene inserito come figlio del .field-row
//  genitore del campo, dopo l'ultimo elemento del row.
//  In questo modo scorre sotto la riga intera senza
//  modificare le dimensioni dei campi di input.
// ─────────────────────────────────────────────────────────────
function _showIcaoTooltip(el, message) {
  _hideIcaoTooltip(el);

  const tip = document.createElement('div');
  tip.className = 'icao-tooltip';
  tip.id = 'tooltip_' + el.id;
  tip.textContent = message;

  // Inserito come ultimo figlio del .field-row:
  // position:absolute lo porta sotto la riga senza
  // influenzare il layout flex dei campi affiancati.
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
//  SALVATAGGIO XML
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
    console.error('[saveFlightPlanXml] Errore nella generazione XML:', err);
    showDialog('Impossibile generare il file XML.');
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

  // Libera la memoria dopo un breve ritardo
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
    // Crea una riga come nodo di testo puro: niente innerHTML,
    // niente spell-check, niente sottolineature del browser.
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

  // ── VALIDATORI CAMPI CRUISE PROFILE ──────────────────────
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

  function isValidRatio(v) {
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
  _attachCruiseFieldValidator('clbRatio', isValidRatio);
  _attachCruiseFieldValidator('dscRatio', isValidRatio);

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

  // auto = true → ricalcolo innescato dal cambio di landing zone:
  // la vista della mappa (centro e zoom) resta invariata.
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
      if (seq !== _routeCalcSeq) return;     // è partito un calcolo più recente
      console.info(data);
      globalData.flightplan = data;
      globalData.routeIcao = { dep: dep, arr: arr };
      printRoute(data, { keepView: auto });

      const dist = data.length != null ? data.length.toFixed(1) : '—';
      log(MSG.LOG_CALC_OK(dep, arr, dist));
      setStatus(MSG.STATUS_ROUTE_OK);
      setField('btnSaveXml', true);
      setFields(['speed', 'altitude', 'clbRatio', 'dscRatio'], true);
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
      climbRate: getSidebarValue('clbRatio').trim(),
      descendRatio: getSidebarValue('dscRatio').trim()
    };
  }

  function getFuelPlanningData() {
    return {
      model: getSidebarValue('plane'),
      cruiseLen: globalData.flightplan.length,
      speed: getSidebarValue('speed').trim(),
      altitude: getSidebarValue('altitude').trim(),
      clbRatio: getSidebarValue('clbRatio').trim(),
      dscRatio: getSidebarValue('dscRatio').trim()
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
    const clbRatio = getSidebarValue('clbRatio');
    const dscRatio = getSidebarValue('dscRatio');

    if (!isValidSpeed(speed)) {
      showDialog('Speed non valida. Inserire un numero positivo (es. 250 o 450.5).');
      return;
    }
    if (!isValidAltitude(altitude)) {
      showDialog('Altitude non valida. Inserire un intero positivo o un livello di volo (es. FL350).');
      return;
    }
    if (clbRatio && !isValidRatio(clbRatio)) {
      showDialog('Clb ratio non valido. Inserire un intero positivo.');
      return;
    }
    if (dscRatio && !isValidRatio(dscRatio)) {
      showDialog('Dsc ratio non valido. Inserire un intero positivo.');
      return;
    }

    clearFuelBreakdown();
    log(MSG.LOG_CRUISE_START(speed, altitude, clbRatio, dscRatio));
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
      console.warn('[btnFuel] Errore di rete:', err.message);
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
    console.warn('[fetchFlightType] Errore di rete:', err.message);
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
    console.warn('[fetchFlightPath] Errore di rete:', err.message);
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
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/lnd-zones');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchLandingZonesByIcao] Errore di rete:', err.message);
    return [];
  }
}

async function fetchSidDenominations(icao, rnw) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/sid/names?rnw=' + rnw);
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchSidDenominations] Errore di rete:', err.message);
    return [];
  }
}

// Ricalcolo automatico dopo il cambio di una landing zone:
// parte solo se esiste già una rotta calcolata e dep/arr ICAO
// sono gli stessi dell'ultimo calcolo. Non ricentra la mappa.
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
      el.selectedIndex = 0;                  // il valore '__clear__' non deve finire nella richiesta
      populateSid([]);
      populateSidTrans([]);
      setFields(['sid', 'sidTrans'], false);
      await maybeAutoRecalcRoute();
      return;
    }
    const sidArray = await fetchSidDenominations(icaoEl.value, el.value);
    if (seq !== _depLzoneSeq) return;        // selezione superata
    // La SID/transizione precedente non vale più per la nuova pista
    populateSid(sidArray);
    populateSidTrans([]);
    setField('sid', sidArray.length > 0);
    setField('sidTrans', false);
    await maybeAutoRecalcRoute();
  });
}


async function fetchSidTransitionDenominations(icao, sid) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/sid/trans-names?sid=' + sid);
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
      el.selectedIndex = 0;                  // '__clear__' non deve finire nella richiesta
      populateSidTrans([]);
      setField('sidTrans', false);
      await maybeAutoRecalcRoute();
      return;
    }
    const sidTrArray = await fetchSidTransitionDenominations(icaoEl.value, el.value);
    if (seq !== _sidSeq) return;             // selezione superata
    // La transizione precedente non vale più per la nuova SID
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
    console.warn('[fetchStarDenominations] Errore di rete:', err.message);
    return [];
  }
}

async function fetchApproachDenominations(icao) {
  try {
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/approach/names');
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchApproachDenominations] Errore di rete:', err.message);
    return [];
  }
}


function setArriveLandingZoneListener() {
  const el = document.getElementById('arrLzone');
  const icaoEl = document.getElementById('arrIcao');
  el.addEventListener('change', async () => {
    const seq = ++_arrLzoneSeq;
    if (el.value === '__clear__') {
      el.selectedIndex = 0;                  // il valore '__clear__' non deve finire nella richiesta
      populateStar([]);
      populateStarTrans([]);
      populateApproach([]);
      populateAppTrans([]);
      setFields(['star', 'starTrans', 'approach', 'appTrans'], false);
      await maybeAutoRecalcRoute();
      return;
    }
    const starArray = await fetchStarDenominations(icaoEl.value, el.value);
    if (seq !== _arrLzoneSeq) return;        // selezione superata
    const appArray = await fetchApproachDenominations(icaoEl.value);
    if (seq !== _arrLzoneSeq) return;
    // STAR/approach e relative transizioni precedenti non valgono più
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
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/star/trans-names?star=' + star);
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchStarTransitionDenominations] Errore di rete:', err.message);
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
    const response = await fetch(API_BASE + '/ports/' + encodeURIComponent(icao) + '/procedures/approach/trans-names?approach=' + app);
    if (!response.ok) return [];
    return await response.json();
  } catch (err) {
    console.warn('[fetchApproachTransitionDenominations] Errore di rete:', err.message);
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

// Trans. di SID / STAR / Approach: nessuna richiesta di dati,
// si ricalcola soltanto la rotta (senza ricentrare la mappa).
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

// Type e Path: nessuna richiesta di dati, si ricalcola soltanto
// la rotta (se già calcolata e con gli stessi ICAO), senza ricentrare.
function setRouteOptionListeners() {
  ['flightType', 'flightPath'].forEach(function (id) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('change', async () => {
      await maybeAutoRecalcRoute();
    });
  });
}

// options.keepView = true → non reimposta centro e zoom della mappa
function printRoute(data, options) {
  const waypointArray = data.waypoints;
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

      case "PORT": {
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

        text = `<div><h1>${point.id} (${point.portType})</h1><hr>Name: ${point.name}<br>Elevation: ${point.elevation}${radioText}${rnwText}${waterText}${heliText}</div>`;
        icon = iconAirport();
        break;
      }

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
    console.warn('[setPlaneComboBox] Errore di rete:', err.message);
    log(MSG.LOG_COMBO_LOAD_FAIL('Plane'));
  }
}

// ══════════════════════════════════════════════════════════════
//  FUEL BREAKDOWN
//
//  Riceve il JSON di FuelDataDTO (valori in lbs, come nel log):
//    taxi, climb, cruise, descend, contingency, reserve, total
//  Ogni voce mostra lbs / kg e una barra proporzionale al totale.
//  Il riquadro vive sotto CALCULATE FUEL (#fuelResult) e viene
//  svuotato quando i dati diventano obsoleti (nuova rotta,
//  nuovo cruise profile, nuovo calcolo o errore).
// ══════════════════════════════════════════════════════════════

const LB_TO_KG = 0.453592;

const FUEL_ROWS = [
  { key: 'taxi',        label: 'TAXI' },
  { key: 'climb',       label: 'CLIMB' },
  { key: 'cruise',      label: 'CRUISE' },
  { key: 'descend',     label: 'DESCEND' },
  { key: 'contingency', label: 'CONTINGENCY', reserve: true },
  { key: 'reserve',     label: 'RESERVE',     reserve: true },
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
  if (total == null) {                       // fallback: somma delle voci presenti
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
//  Pulsante nella topbar (#metarToggle) che apre/chiude il
//  pannello flottante #metarPanel.
//  Richiesta: GET /utils/metar?ICAO=XXXX  (API_BASE + endpoint)
//
//  Il backend restituisce il JSON dell'API AviationWeather
//  (https://aviationweather.gov/data/api/): in genere un array
//  con un solo oggetto. Campi usati:
//    icaoId, name, fltCat, obsTime (epoch s), wdir, wspd, wgst,
//    visib, clouds[{cover,base}], cover, vertVis, temp, dewp,
//    altim (hPa), wxString, rawOb
//  Tutti i valori sono trattati come opzionali.
//  Il contenuto remoto viene inserito solo via textContent.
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

  const reqId = ++_metarReqId;   // scarta risposte di ricerche superate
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

  // Header: ICAO + nome + flight category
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

  // Griglia dati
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

// ── Formattatori ─────────────────────────────────────────────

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
  // AviationWeather: statute miles, stringa tipo "6+" quando >= 6 SM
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
  const hpa = n < 100 ? n * 33.8639 : n;     // difensivo: se arriva in inHg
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
//  ICONE AERONAUTICHE
//
//  Ogni funzione restituisce una stringa SVG inline che può
//  essere passata direttamente ad addCustomMarker() come
//  parametro iconHtmlOrUrl.
//
//  Uso:
//    addCustomMarker(lat, lng, iconFix(), [28, 28], 'PODET');
//    addCustomMarker(lat, lng, iconVor('#534AB7'), [32, 32], 'VOR');
//
//  Tutte le funzioni accettano un parametro opzionale color
//  (stringa colore CSS). Se omesso viene usato il colore
//  convenzionale ICAO.
//
//  Dimensione consigliata per addCustomMarker: [28, 28]
//  Per aeroporti: [32, 32]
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
//  Triangolo vuoto, verde ICAO.
//  Rappresenta un punto di riporto (intersection fix).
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
//  Cerchio + dot centrale + antenna.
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
//  Quadrato ruotato 45° (DME) + cerchio + dot (NDB).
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
//  Triangolo + rettangolo pieno alla base (freccia direzionale).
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
//  Come LDA ma con perimetro tratteggiato.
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
//  Quadrato ruotato 45° (diamante vuoto).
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
//  Esagono (rosa dei venti stilizzata) + dot centrale.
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
//  Esagono VOR + cerchio interno (NDB).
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
//  Esagono VOR + triangolo interno pieno (TACAN).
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
//  Triangolo pieno, verde (Standard Instrument Departure).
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
//  Triangolo pieno invertito, arancione (Standard Arrival Route).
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
//  Diamante pieno, ambra (Final Approach Fix e simili).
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
//  WAYPOINT GENERICO
//  Triangolo vuoto, grigio.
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
//  Rettangolo con freccia verso l'alto: indica la soglia
//  di inizio pista (threshold).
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
//  Rettangolo con freccia verso il basso: indica la fine
//  della pista (stopway / displaced threshold).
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
//  Rettangolo con lettera H interna, blu.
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
//  INTERSEZIONE DI AEROVIA
//  Stella a 5 punte, convenzione ICAO per i punti in cui
//  più aerovie si intersecano.
//
//  variant: 'outline'  — stella vuota (default, standard ICAO)
//           'filled'   — stella piena
//           'cross'    — cerchio con X interna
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
//  AEROPORTO
//  Cerchio con croce piste + diagonali attenuate, rosso.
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