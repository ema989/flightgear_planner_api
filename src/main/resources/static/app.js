/* ═══════════════════════════════════════════════════════════════
   app.js  —  FlightMap Navigation System
   Spring Boot frontend companion
═══════════════════════════════════════════════════════════════ */

'use strict';

// ══════════════════════════════════════════════════════════════
//  Global data
// ══════════════════════════════════════════════════════════════

const globalData = {
  flightplan: null
}

// ══════════════════════════════════════════════════════════════
//  CONFIGURAZIONE
// ══════════════════════════════════════════════════════════════

const API_BASE = 'http://127.0.0.1:8080';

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

// ──────────────────────────────────────────────────────────────
//  resetMap(options)
//
//  Pulisce la mappa e la prepara per il successivo utilizzo.
//  Tutte le opzioni sono facoltative.
//
//  options: {
//    markers:   bool       rimuove i marker            (default true)
//    polylines: bool       rimuove le polyline          (default true)
//    circles:   bool       rimuove le aree circolari    (default true)
//    view:      bool       ripristina centro e zoom     (default true)
//    center:    [lat, lng] centro custom                (default MAP_DEFAULT_CENTER)
//    zoom:      number     zoom custom                  (default MAP_DEFAULT_ZOOM)
//  }
// ──────────────────────────────────────────────────────────────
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

// ──────────────────────────────────────────────────────────────
//  addStandardMarker(lat, lng, color, popupContent)
//  color: stringa colore CSS  —  returns: Leaflet marker
// ──────────────────────────────────────────────────────────────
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

// ──────────────────────────────────────────────────────────────
//  addCustomMarker(lat, lng, iconHtmlOrUrl, size, popupContent)
//  iconHtmlOrUrl: SVG/HTML inline oppure URL immagine
//  size: [width, height] px  —  returns: Leaflet marker
// ──────────────────────────────────────────────────────────────
function addCustomMarker(lat, lng, iconHtmlOrUrl, size, popupContent) {
  size = size || [32, 32];
  const icon = iconHtmlOrUrl.trim().charAt(0) === '<'
    ? L.divIcon({
      className: '',
      html: iconHtmlOrUrl,
      iconSize: size,
      iconAnchor: [size[0] / 2, size[1]],
      popupAnchor: [0, -size[1]],
    })
    : L.icon({
      iconUrl: iconHtmlOrUrl,
      iconSize: size,
      iconAnchor: [size[0] / 2, size[1]],
      popupAnchor: [0, -size[1]],
    });
  const marker = L.marker([lat, lng], { icon }).addTo(layers.markers);
  if (popupContent) marker.bindPopup(popupContent);
  return marker;
}

// ──────────────────────────────────────────────────────────────
//  addMarkerList(defs[])
//
//  Aggiunge una lista di marker e adegua zoom/centro su tutti.
//  Ogni def: { lat, lng, type:'standard'|'custom',
//              color, iconHtml, iconUrl, size, popup }
//  returns: array di Leaflet marker
// ──────────────────────────────────────────────────────────────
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

// ──────────────────────────────────────────────────────────────
//  addPolyline(coordsList, options)
//  coordsList: array di [lat, lng]
//  Gestisce il wrap-around al meridiano +/-180.
//  returns: array di Leaflet polyline
// ──────────────────────────────────────────────────────────────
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

// ──────────────────────────────────────────────────────────────
//  addCircleArea(lat, lng, radiusMeters, color, opacity)
//  returns: Leaflet circle
// ──────────────────────────────────────────────────────────────
function addCircleArea(lat, lng, radiusMeters, color, opacity) {
  color = color || '#00c8e0';
  opacity = opacity !== undefined ? opacity : 0.25;
  return L.circle([lat, lng], {
    radius: radiusMeters,
    color: color, weight: 1.5, opacity: 0.7,
    fillColor: color, fillOpacity: opacity,
  }).addTo(layers.circles);
}

// ──────────────────────────────────────────────────────────────
//  clearMarkers / clearPolylines / clearCircles / clearAll
//  removeMapObject(leafletRef)
// ──────────────────────────────────────────────────────────────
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
//
//  showDialog(message)
//
//  Mostra una dialog modale centrata sullo schermo.
//  Il resto della pagina e' bloccato dall'overlay semitrasparente.
//  L'utente chiude premendo OK (o Invio / Escape).
//  message puo' contenere HTML.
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
//
//  setField(id, enabled)       singolo elemento
//  setFields(ids[], enabled)   lista di elementi
//  setAllFields(enabled)       tutti gli elementi
//  isFieldEnabled(id)          true se abilitato
// ══════════════════════════════════════════════════════════════

const SIDEBAR_FIELDS = [
  'depIcao', 'depLzone',
  'arrIcao', 'arrLzone',
  'flightType', 'flightPath',
  'sid', 'sidTrans',
  'star', 'starTrans',
  'approach', 'appTrans',
  'btnCalculate',
  'speed', 'altitude', 'clbRatio', 'dscRatio',
  'btnAddCruise',
  'plane', 'btnFuel',
  'logOutput',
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
//
//  Tutte le funzioni accettano items come:
//    array di stringhe:       ['IFR', 'VFR', 'SVFR']
//    array di {value, label}: [{value:'I', label:'IFR'}, ...]
//
//  Combo CON annullamento (L.zone, SID, Trans., STAR, App.):
//    populateClearableCombo(id, items)
//    Aggiunge "- Clear -" dopo il placeholder; se selezionata
//    riporta la combobox al prompt originale.
//
//  Combo SENZA annullamento (Type, Path, Plane):
//    populateCombo(id, items)
//
//  Scorciatoie gia' mappate sull'ID corretto:
//    populateDepLzone   populateArrLzone
//    populateType       populatePath
//    populateSid        populateSidTrans
//    populateStar       populateStarTrans
//    populateApproach   populateAppTrans
//    populatePlane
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

// Scorciatoie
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
//
//  apiFetch(endpoint, options)
//  Wrapper generico. Restituisce { status, ok, data }.
//  data: oggetto JS gia' parsato dal JSON (o testo grezzo).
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
//  initIcaoField(id, onComplete)
//
//  Gestisce un campo di testo ICAO:
//  - Max 4 caratteri (A-Z 0-9), sempre in maiuscolo.
//  - Caratteri non validi rimossi silenziosamente.
//  - Al 4 carattere chiama checkIcaoExistence(icao, el):
//      se l'ICAO non esiste nel DB il campo diventa rosso
//      e appare una tooltip di errore sotto il campo.
//  - Alla cancellazione di qualsiasi carattere (da 4 a <4):
//      bordo rosso e tooltip spariscono immediatamente.
//  - onComplete: callback opzionale chiamata al 4 carattere
//      con la stringa ICAO valida come argomento.
//
//  checkIcaoExistence(icao, elOrId)
//  Puo' essere chiamata manualmente passando ICAO e
//  l'elemento DOM o il suo ID.
//  Endpoint: GET /ports/existence?ICAO=XXXX
//    HTTP 200  -> ICAO valido, nessun errore mostrato
//    altro     -> ICAO non trovato, bordo rosso + tooltip
// ══════════════════════════════════════════════════════════════

function initIcaoField(id, onComplete) {
  const el = document.getElementById(id);
  if (!el) { console.warn('[initIcaoField] non trovato: ' + id); return; }

  el.addEventListener('input', function () {
    const raw = el.value;
    const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '');

    if (el.value !== clean) {
      const pos = Math.max(0, el.selectionStart - (raw.length - clean.length));
      el.value = clean;
      try { el.setSelectionRange(pos, pos); } catch (_) { }
    }

    // Qualsiasi cancellazione sotto i 4 caratteri: azzera errore
    if (clean.length < 4) {
      _clearIcaoError(el);
      if (id === 'depIcao') {
        setFields(['depLzone', 'sid', 'sidTrans'], false);
        populateDepLzone([]);
        populateSid([]);
        populateSidTrans([]);
      }
      if (id === 'arrIcao') {
        setFields(['arrLzone', 'star', 'starTrans', 'approach', 'appTrans'], false);
        populateArrLzone([]);
        populateStar([]);
        populateStarTrans([]);
        populateApproach([]);
        populateAppTrans([]);
      }
    }

    // Al 4 carattere: verifica e callback
    if (clean.length === 4) {
      checkIcaoExistence(clean, el);
      if (typeof onComplete === 'function') onComplete(clean);
    }
  });
}

async function checkIcaoExistence(icao, elOrId) {
  const el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
  if (!el) return;
  try {
    const response = await fetch(
      API_BASE + '/ports/existence?ICAO=' + encodeURIComponent(icao)
    );
    if (!response.ok) {
      _setIcaoError(el, 'Codice ICAO "' + icao + '" non trovato nel database.');
    } else {
      _clearIcaoError(el);
    }
  } catch (err) {
    console.warn('[checkIcaoExistence] Errore di rete:', err.message);
  }
}

function _setIcaoError(el, message) {
  el.classList.add('icao-error');
  _showIcaoTooltip(el, message);
}

function _clearIcaoError(el) {
  el.classList.remove('icao-error');
  _hideIcaoTooltip(el);
}

function _showIcaoTooltip(el, message) {
  _hideIcaoTooltip(el);
  const tip = document.createElement('div');
  tip.className = 'icao-tooltip';
  tip.id = 'tooltip_' + el.id;
  tip.textContent = message;
  el.insertAdjacentElement('afterend', tip);
}

function _hideIcaoTooltip(el) {
  const tip = document.getElementById('tooltip_' + el.id);
  if (tip) tip.remove();
}

// ══════════════════════════════════════════════════════════════
//  UTILITY
// ══════════════════════════════════════════════════════════════

function log(msg) {
  const el = document.getElementById('logOutput');
  if (el) {
    const ts = new Date().toTimeString().slice(0, 8);
    el.value += '[' + ts + '] ' + msg + '\n';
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

async function initUI() {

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

  // ── CALCULATE ────────────────────────────────────────────
  document.getElementById('btnCalculate').addEventListener('click', async function () {
    const dep = (getSidebarValue('depIcao') || '').trim();
    const arr = (getSidebarValue('arrIcao') || '').trim();
    if (!dep || !arr) { log('Inserire Dep e Arr ICAO'); return; }
    log('Calculate: ' + dep + ' -> ' + arr);

    const requestObj = getRutePlanningData();

    try {
      const response = await fetch(API_BASE + "/nav", {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify(requestObj)
      });

      if (!response.ok) {
        console.warn(response.status)
        showDialog("Route not found.");
        return;
      }

      const data = await response.json();
      console.info(data);
      globalData.flightplan = data;
      printRoute(data);
      setFields(['speed', 'altitude', 'clbRatio', 'dscRatio', 'btnAddCruise'], true);
    } catch (err) {
      console.error(err);
    }
  });

  function getRutePlanningData() {
    return {
      icaoDep: getSidebarValue('depIcao'),
      depLnz: getSidebarValue('depLzone'),
      sid: getSidebarValue('sid'),
      sidTr: getSidebarValue('sidTrans'),
      icaoArr: getSidebarValue('arrIcao'),
      arrLnz: getSidebarValue('arrLzone'),
      star: getSidebarValue('star'),
      starTr: getSidebarValue('starTrans'),
      approach: getSidebarValue('approach'),
      approachTr: getSidebarValue('appTrans'),
      airwayType: getSidebarValue('flightType'),
      pathAlgorithm: getSidebarValue('flightPath')
    }
  }

  // ── ADD CRUISE PROFILE ────────────────────────────────────
  document.getElementById('btnAddCruise').addEventListener('click', async function () {
    log('Cruise profile: spd=' + getSidebarValue('speed')
      + ' alt=' + getSidebarValue('altitude')
      + ' clb=' + getSidebarValue('clbRatio')
      + ' dsc=' + getSidebarValue('dscRatio'));

    const requestObj = getRutePlanningData();
    const speed = document.getElementById('speed').value;
    const altitude = document.getElementById('altitude').value;
    const clbRatio = document.getElementById('clbRatio').value;
    const dscRatio = document.getElementById('dscRatio').value;

    console.info("Speed -> " + speed);
    console.info("Altitude -> " + altitude);
    console.info("Clb -> " + clbRatio);
    console.info("Dsc -> " + dscRatio);

    try {
      const response = await fetch(API_BASE + `/nav?speed=${speed}&altitude=${altitude}&clbRatio=${clbRatio}&dscRatio=${dscRatio}`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify(requestObj)
      });

      if (!response.ok) {
        console.warn(response.status)
        showDialog("Cruise profile data not valid.");
        return;
      }

      const data = await response.json();
      console.info(data);
      globalData.flightplan = data;
      printRoute(data);
      setFields(['plane', 'btnFuel', 'logOutput'], true);
    } catch (err) {
      console.error(err);
    }
  });

  // ── CALCULATE FUEL ────────────────────────────────────────
  document.getElementById('btnFuel').addEventListener('click', async function () {
    const plane = getSidebarValue('plane');
    if (!plane) { log('Selezionare il tipo di aeromobile'); return; }
    log('Calcolo carburante per: ' + plane);

    const model = document.getElementById('plane').value;
    const clbTime = globalData.flightplan.climbTime_h;
    const crTime = globalData.flightplan.cruiseTime_h;
    const dscTime = globalData.flightplan.descendTime_h;

    try {
      const response = await fetch(API_BASE + `/plane/fuel?model=` + encodeURIComponent(model) + `&clbTime=${clbTime}&crTime=${crTime}&dscTime=${dscTime}`);
      if (response.ok) {
        const data = await response.json();
        console.info(data);
      }
    } catch (err) {
      console.warn('[checkIcaoExistence] Errore di rete:', err.message);
    }
  });

  // ── ESC chiude sidebar ────────────────────────────────────
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && sidebar.classList.contains('open')) {
      sidebarToggle.click();
    }
  });
}

// ══════════════════════════════════════════════════════════════
//  AGGIUNTE DA SISTEMARE
// ══════════════════════════════════════════════════════════════

async function fetchFlightType() {
  try {
    const response = await fetch(API_BASE + '/nav/seg');

    if (!response.ok)
      return [];
    const array = await response.json();
    return array;
  }
  catch (err) {
    console.warn('[fetchFlightType] Errore di rete:', err.message);
    return [];
  }
}

async function setFlightTypeComboBox() {
  var array = await fetchFlightType();
  if (array.length === 0)
    return;
  populateType(array);
  document.getElementById('flightType').selectedIndex = 1;
  setField('flightType', true);
}

async function fetchFlightPath() {
  try {
    const response = await fetch(API_BASE + '/nav/algo');

    if (!response.ok)
      return [];
    const array = await response.json();
    return array;
  }
  catch (err) {
    console.warn('[fetchFlightPath] Errore di rete:', err.message);
    return [];
  }
}

async function setFlightPathComboBox() {
  const array = await fetchFlightPath();
  if (array.length == 0)
    return;
  populatePath(array);
  document.getElementById('flightPath').selectedIndex = 1;
  setField('flightPath', true);
}

async function fetchLandingZonesByIcao(icao) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/lndzone`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchLandingZonesByIcao] Errore di rete:', err.message);
    return [];
  }
}

function setDepartureIcaoListener() {
  const el = document.getElementById('depIcao');

  el.addEventListener('input', async () => {
    if (el.value.length < 4 && !(await checkIcaoExistence(el.value)))
      return;

    const lndZoneArray = await fetchLandingZonesByIcao(el.value);
    if (lndZoneArray.length === 0)
      return;
    populateDepLzone(lndZoneArray);
    setField('depLzone', true);
  });
}

function setArriveIcaoListener() {
  const el = document.getElementById('arrIcao');

  el.addEventListener('input', async () => {
    if (el.value.length < 4 && !(await checkIcaoExistence(el.value)))
      return;

    const lndZoneArray = await fetchLandingZonesByIcao(el.value);
    if (lndZoneArray === 0)
      return;
    populateArrLzone(lndZoneArray);
    setField('arrLzone', true);
  });
}

async function fetchSidDenominations(icao, rnw) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/sid/names?rnw=${rnw}`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchSidDenominations] Errore di rete:', err.message);
    return [];
  }
}

function setDepartureLandingZoneListener() {
  const el = document.getElementById('depLzone');
  const icaoEl = document.getElementById('depIcao');

  el.addEventListener('change', async () => {
    if (el.value === '__clear__') {
      populateSid([]);
      populateSidTrans([]);
      setFields(['sid', 'sidTrans'], false);
      return;
    }

    const sidArray = await fetchSidDenominations(icaoEl.value, el.value);
    if (sidArray.length === 0)
      return;
    populateSid(sidArray);
    setField('sid', true);
  });
}

async function fetchSidTransitionDenominations(icao, sid) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/sid/transNames?sid=${sid}`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchSidTransitionDenominations] Errore di rete:', err.message);
    return [];
  }
}

function setSidListener() {
  const el = document.getElementById('sid');
  const icaoEl = document.getElementById('depIcao');

  el.addEventListener('change', async () => {
    if (el.value === '__clear__') {
      populateSidTrans([]);
      setField('sidTrans', false);
      return;
    }

    const sidTrArray = await fetchSidTransitionDenominations(icaoEl.value, el.value);
    if (sidTrArray.length === 0)
      return;
    populateSidTrans(sidTrArray);
    setField('sidTrans', true);
  });
}

async function fetchStarDenominations(icao, rnw) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/star/names?rnw=${rnw}`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchStarDenominations] Errore di rete:', err.message);
    return [];
  }
}

async function fetchApproachDenominations(icao) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/approach/names`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchStarDenominations] Errore di rete:', err.message);
    return [];
  }
}

function setArriveLandingZoneListener() {
  const el = document.getElementById('arrLzone');
  const icaoEl = document.getElementById('arrIcao');

  el.addEventListener('change', async () => {
    if (el.value === '__clear__') {
      populateStar([]);
      populateStarTrans([]);
      setFields(['star', 'starTrans', 'approach', 'appTrans'], false);
      return;
    }

    const starArray = await fetchStarDenominations(icaoEl.value, el.value);
    if (starArray.length != 0) {
      populateStar(starArray);
      setField('star', true);
    }

    const appArray = await fetchApproachDenominations(icaoEl.value);
    if (appArray.length != 0) {
      populateApproach(appArray);
      setField('approach', true);
    }
  });
}

async function fetchStarTransitionDenominations(icao, star) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/star/transNames?star=${star}`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchStarTransitionDenominations] Errore di rete:', err.message);
    return [];
  }
}

function setStarListener() {
  const el = document.getElementById('star');
  const icaoEl = document.getElementById('arrIcao');

  el.addEventListener('change', async () => {
    if (el.value === '__clear__') {
      populateStarTrans([]);
      setField('starTrans', false);
      return;
    }

    const starTrArray = await fetchStarTransitionDenominations(icaoEl.value, el.value);
    if (starTrArray.length === 0)
      return;
    populateStarTrans(starTrArray);
    setField('starTrans', true);
  });
}

async function fetchApproachTransitionDenominations(icao, app) {
  try {
    const response = await fetch(API_BASE + `/ports/${encodeURIComponent(icao)}/procedures/approach/transNames?approach=${app}`);

    if (!response.ok)
      return [];
    return await response.json();
  }
  catch (err) {
    console.warn('[fetchStarTransitionDenominations] Errore di rete:', err.message);
    return [];
  }
}

function setApproachListener() {
  const el = document.getElementById('approach');
  const icaoEl = document.getElementById('arrIcao');

  el.addEventListener('change', async () => {
    if (el.value === '__clear__') {
      populateAppTrans([]);
      setField('appTrans', false);
      return;
    }

    const appTrArray = await fetchStarTransitionDenominations(icaoEl.value, el.value);
    if (appTrArray.length === 0)
      return;
    populateAppTrans(appTrArray);
    setField('appTrans', true);
  });
}

function printRoute(data) {
  const waypointArray = data.waypointList;
  const coordsArray = new Array();
  var point;
  var pointType = null;
  var coords = null;
  var icon = null;
  var text = null;

  // text = `${wp.id} (${pointType})`;

  for (const wp of waypointArray) {
    point = wp.point;
    pointType = wp.point.mapPointType;
    coords = [wp.coordinates.latitude, wp.coordinates.longitude];

    switch (pointType) {
      case "CUSTOM_POINT":
        icon = iconWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "FIX":
        icon = iconFix();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "LANDING_ZONE_START":
        icon = iconRunwayWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "LANDING_ZONE_END":
        icon = iconRunwayWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "LANDING_ZONE_HELIPAD":
        icon = iconRunwayWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "INTERSECTION":
        icon = iconIntersection();
        text = `<div>
                <h1>${point.id} (${point.mapPointType})</h1>
                </div>`;
        break;
      case "NAV_AID":
        switch (wp.point.navAidType) {
          case "LDA":
            icon = iconLda();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "SDF":
            icon = iconSdf();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "DME":
            icon = iconDme();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "NDB":
            icon = iconNdb();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "NDB_DME":
            icon = iconNdbDme();
            break;
          case "VOR":
            icon = iconVor();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}<br>
                Mag. variation: ${point.magneticVariation}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "VOR_DME":
            icon = iconVorDme();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}<br>
                Mag. variation: ${point.magneticVariation}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          case "VORTAC":
            icon = iconVortac();
            text = `<div>
                <h1>${point.id} (${point.navAidType})</h1>
                <hr>
                <p>
                Name: ${point.name}<br>
                Frequency: ${point.frequency}<br>
                Range: ${point.range}<br>
                Mag. variation: ${point.magneticVariation}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                By airway: ${wp.airway}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
            break;
          default:
            icon = iconWaypoint();
        }
        break;
      case "PORT":
        let radioArr = point.radioStationList;
        let landRnwArr = point.landRnwList;
        let waterRnwArr = point.waterRnwlist;
        let helipadArr = point.helipadList;

        let radioText = '';
        let rnwText = '';
        let waterText = '';
        let heliText = '';

        if (radioArr != null && radioArr.length > 0) {
          radioText += '<hr>Radios:'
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

        text = `<div>
                <h1>${point.id} (${point.portType})</h1>
                <hr>
                Name: ${point.name}<br>
                Elevation: ${point.elevation}`;
        text += radioText;
        text += rnwText;
        text += waterText;
        text += heliText;
        text += '</div>';
        icon = iconAirport();
        break;
      case "SID_WAYPOINT":
        icon = iconSidWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "SID_TRANSITION_WAYPOINT":
        icon = iconSidWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "SID_RUNWAY_TRANSITION":
        icon = iconSidWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "STAR_WAYPOINT":
        icon = iconStarWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "STAR_TRANSITION_WAYPOINT":
        icon = iconStarWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "STAR_RUNWAY_TRANSITION":
        icon = iconStarWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "APPROACH_WAYPOINT":
        icon = iconApproachWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      case "APPROACH_TRANSITION_WAYPOINT":
        icon = iconApproachWaypoint();
        text = `<div>
                <h1>${point.id} (${pointType})</h1>
                <hr>
                <p>
                Altitude restriction: ${wp.altitudeRestriction}<br>
                Restriction type: ${wp.restrictionType}
                <hr>
                Altitude: ${wp.altitude}<br>
                Bearing: ${wp.bearing}<br>
                Distance: ${wp.distance.toFixed(2)}<br>
                Mag. declination: ${wp.magneticDeclination}<br>
                Latitude: ${coords[0]}<br>
                Longitude: ${coords[1]}
                </p>
                </div>`;
        break;
      default:
        icon = iconWaypoint();
        text = `<div>
                <h1>${point.id} (${point.mapPointType})</h1>
                </div>`;
    }
    addCustomMarker(coords[0], coords[1], icon, [30, 30], text);
    coordsArray.push(coords);
  }
  addPolyline(coordsArray);
}

async function setPlaneComboBox() {
  try {
    const response = await fetch(API_BASE + '/plane');
    if (response.ok) {
      const data = await response.json();
      console.info(data);
      populatePlane(data);
    }
  } catch (err) {
    console.warn('[checkIcaoExistence] Errore di rete:', err.message);
  }
}

// ══════════════════════════════════════════════════════════════
//  BOOTSTRAP
// ══════════════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', async function () {
  initMap();
  await initUI();
  await setFlightTypeComboBox();
  await setFlightPathComboBox();
  await setPlaneComboBox();
  setFields(['depIcao', 'arrIcao'], true);
  setDepartureIcaoListener();
  setArriveIcaoListener();
  setDepartureLandingZoneListener();
  setDepartureLandingZoneListener();
  setSidListener();
  setArriveLandingZoneListener();
  setStarListener();
  setApproachListener();

  setField('btnCalculate', true);

  log('FlightMap Navigation System inizializzato.');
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
//  VOR-NDB
//  Esagono VOR + cerchio interno (NDB).
// ──────────────────────────────────────────────────────────────
function iconVorDme(color) {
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
//  WAYPOINT PISTA / HELIPAD
//  Rettangolo con lettera H interna, blu.
// ──────────────────────────────────────────────────────────────
function iconRunwayWaypoint(color) {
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