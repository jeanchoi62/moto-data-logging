import { useEffect, useMemo, useState } from "react";
import { MapContainer, TileLayer, Polyline, CircleMarker, useMap } from "react-leaflet";
import "leaflet/dist/leaflet.css";

/*
  Setup:  npm install leaflet react-leaflet
          (react-leaflet 4.x for React 18, 5.x for React 19)

  Usage:  <SpeedMapAnimation points={rows} />

  `rows` can be your gps_points rows as-is. Each point needs a latitude, a longitude
  and a time. These field names are all accepted:
      latitude  | lat
      longitude | lng | lon
      recorded_at | time

  The time can be:
      - a database TIME string such as "09:17:02" (or "09:17:02.5")
      - an ISO date-time string, a Date, or a number
        (numbers are milliseconds; pass timeUnit="s" if yours are seconds)

  Order the query chronologically, e.g.
      SELECT latitude, longitude, recorded_at
      FROM gps_points
      JOIN laps ON laps.lap_id = gps_points.fk_lap_id
      WHERE laps.session_id_fk = 1
      ORDER BY fk_lap_id, point_sequence;

  Speed is the distance travelled divided by the time taken, averaged over a small
  window of neighbouring points (`smoothing`) so GPS jitter doesn't make the mph jump around.
*/

const N_BINS = 24; // speed colors are grouped into bins so the route is drawn as few polylines
const UNITS = {
  mph: { label: "mph", factor: 2.236936 }, // from m/s
  kmh: { label: "km/h", factor: 3.6 },
};

const toRad = (deg) => (deg * Math.PI) / 180;

// Distance in meters between two lat/lng points
function haversine(a, b) {
  const R = 6371000;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(h));
}

// Blue (slow) to red (fast)
const binColor = (bin) => `hsl(${Math.round((1 - (bin + 0.5) / N_BINS) * 240)}, 85%, 48%)`;

const formatClock = (sec) => {
  const s = Math.floor(sec);
  return `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
};

// "09:17:02" or "09:17:02.5" (a database TIME with no date)
const TIME_OF_DAY = /^\s*(\d{1,2}):(\d{2})(?::(\d{2}(?:\.\d+)?))?\s*$/;

function parseTime(t, timeUnit) {
  if (typeof t === "number") return timeUnit === "s" ? t : t / 1000;
  if (t instanceof Date) return t.getTime() / 1000;
  if (typeof t === "string") {
    const m = TIME_OF_DAY.exec(t);
    if (m) return Number(m[1]) * 3600 + Number(m[2]) * 60 + Number(m[3] || 0);
  }
  return new Date(t).getTime() / 1000;
}

// Clean the input, compute per-segment speed, and group the route into same-color runs
function prepareTrack(points, timeUnit, smoothing) {
  // Parse in the order given. Time-of-day values have no date, so if the clock jumps
  // backwards by a lot (past midnight) add a day to keep time moving forward.
  let dayOffset = 0;
  let prev = null;
  const parsed = (points || []).map((p) => {
    const rawTime = p.recorded_at ?? p.time;
    let sec = parseTime(rawTime, timeUnit);
    if (typeof rawTime === "string" && TIME_OF_DAY.test(rawTime) && Number.isFinite(sec)) {
      if (prev !== null && sec + dayOffset < prev - 43200) dayOffset += 86400;
      sec += dayOffset;
      prev = sec;
    }
    return {
      lat: Number(p.latitude ?? p.lat),
      lng: Number(p.longitude ?? p.lng ?? p.lon),
      sec,
    };
  });

  const cleaned = parsed
    .filter((p) => Number.isFinite(p.lat) && Number.isFinite(p.lng) && Number.isFinite(p.sec))
    .sort((a, b) => a.sec - b.sec)
    .filter((p, i, arr) => i === 0 || p.sec > arr[i - 1].sec); // drop duplicate timestamps

  if (cleaned.length < 2) return null;

  const t0 = cleaned[0].sec;
  const pts = cleaned.map((p) => ({ lat: p.lat, lng: p.lng, t: p.sec - t0 }));

  // Running distance along the route (meters)
  const cum = [0];
  for (let i = 1; i < pts.length; i++) {
    cum.push(cum[i - 1] + haversine(pts[i - 1], pts[i]));
  }

  // Speed (m/s) of the segment between point i and point i + 1, averaged over
  // `smoothing` neighbouring segments on each side to cancel out GPS jitter
  const w = Math.max(0, Math.floor(smoothing));
  const segSpeed = [];
  for (let i = 0; i < pts.length - 1; i++) {
    const from = Math.max(0, i - w);
    const to = Math.min(pts.length - 1, i + 1 + w);
    segSpeed.push((cum[to] - cum[from]) / (pts[to].t - pts[from].t));
  }

  // Color scale runs from the 2nd to the 98th percentile so one GPS glitch doesn't wash it out
  const sorted = [...segSpeed].sort((a, b) => a - b);
  const pick = (q) => sorted[Math.min(sorted.length - 1, Math.floor(q * (sorted.length - 1)))];
  const lo = pick(0.02);
  const hi = pick(0.98);
  const range = hi - lo || 1;
  const segBin = segSpeed.map((v) =>
    Math.max(0, Math.min(N_BINS - 1, Math.floor(((v - lo) / range) * N_BINS)))
  );

  // Merge consecutive segments with the same color into one polyline
  const runs = [];
  const runOfSeg = [];
  segBin.forEach((bin, i) => {
    const last = runs[runs.length - 1];
    if (last && last.bin === bin) {
      last.positions.push([pts[i + 1].lat, pts[i + 1].lng]);
    } else {
      runs.push({
        bin,
        startSeg: i,
        positions: [
          [pts[i].lat, pts[i].lng],
          [pts[i + 1].lat, pts[i + 1].lng],
        ],
        style: { color: binColor(bin), weight: 5, lineCap: "round", lineJoin: "round" },
      });
    }
    runOfSeg.push(runs.length - 1);
  });

  return { pts, segSpeed, segBin, runs, runOfSeg, lo, hi, duration: pts[pts.length - 1].t };
}

// Index of the segment that contains time t (binary search)
function findSegment(pts, t) {
  let lo = 0;
  let hi = pts.length - 2;
  while (lo < hi) {
    const mid = (lo + hi + 1) >> 1;
    if (pts[mid].t <= t) lo = mid;
    else hi = mid - 1;
  }
  return lo;
}

function FitRoute({ positions }) {
  const map = useMap();
  useEffect(() => {
    map.fitBounds(positions, { padding: [30, 30] });
  }, [map, positions]);
  return null;
}

function Follow({ position, enabled }) {
  const map = useMap();
  useEffect(() => {
    if (enabled) map.panTo(position, { animate: false });
  }, [map, position, enabled]);
  return null;
}

function Player({ track }) {
  const { pts, segSpeed, segBin, runs, runOfSeg, lo, hi, duration } = track;

  const [elapsed, setElapsed] = useState(0); // seconds since the first point
  const [playing, setPlaying] = useState(false);
  const [rate, setRate] = useState(1);
  const [unit, setUnit] = useState("mph");
  const [follow, setFollow] = useState(false);

  // New data: start over
  useEffect(() => {
    setElapsed(0);
    setPlaying(false);
  }, [track]);

  // Animation loop
  useEffect(() => {
    if (!playing) return;
    let frame;
    let last = null;
    const step = (now) => {
      if (last !== null) {
        const dt = (now - last) / 1000;
        setElapsed((prev) => Math.min(duration, prev + dt * rate));
      }
      last = now;
      frame = requestAnimationFrame(step);
    };
    frame = requestAnimationFrame(step);
    return () => cancelAnimationFrame(frame);
  }, [playing, rate, duration]);

  // Stop at the end
  useEffect(() => {
    if (elapsed >= duration) setPlaying(false);
  }, [elapsed, duration]);

  const allPositions = useMemo(() => pts.map((p) => [p.lat, p.lng]), [pts]);

  // Where the marker is right now (interpolated between the two surrounding points)
  const seg = findSegment(pts, elapsed);
  const a = pts[seg];
  const b = pts[seg + 1];
  const f = Math.min(1, Math.max(0, (elapsed - a.t) / (b.t - a.t)));
  const current = [a.lat + (b.lat - a.lat) * f, a.lng + (b.lng - a.lng) * f];

  // Trail: finished runs never change, so only the run in progress is rebuilt each frame
  const runIdx = runOfSeg[seg];
  const run = runs[runIdx];
  const completedRuns = useMemo(() => runs.slice(0, runIdx), [runs, runIdx]);
  const activeTrail = [...run.positions.slice(0, seg - run.startSeg + 1), current];

  const { factor, label } = UNITS[unit];
  const speed = segSpeed[seg] * factor;
  const speedColor = binColor(segBin[seg]);

  const handlePlay = () => {
    if (elapsed >= duration) setElapsed(0);
    setPlaying((p) => !p);
  };

  return (
    <div>
      <div style={{ position: "relative" }}>
        <MapContainer center={allPositions[0]} zoom={15} style={{ height: 480, width: "100%" }}>
          <TileLayer
            url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
            attribution="&copy; OpenStreetMap contributors"
          />
          <FitRoute positions={allPositions} />
          <Follow position={current} enabled={follow} />

          {/* Faint full route so you can see what's coming */}
          <Polyline positions={allPositions} pathOptions={{ color: "#777", weight: 3, opacity: 0.35 }} />

          {completedRuns.map((r, i) => (
            <Polyline key={i} positions={r.positions} pathOptions={r.style} />
          ))}
          <Polyline positions={activeTrail} pathOptions={run.style} />

          <CircleMarker
            center={current}
            radius={9}
            pathOptions={{ color: "#fff", weight: 3, fillColor: speedColor, fillOpacity: 1 }}
          />
        </MapContainer>

        <div style={{ ...styles.hud, borderLeftColor: speedColor }}>
          <span style={styles.hudSpeed}>{Math.round(speed)}</span>
          <span style={styles.hudUnit}>{label}</span>
        </div>
      </div>

      <div className="d-flex flex-wrap align-items-center gap-2 mt-3">
        <button type="button" className="btn btn-dark btn-sm" onClick={handlePlay}>
          {playing ? "Pause" : elapsed >= duration ? "Replay" : "Play"}
        </button>
        <button
          type="button"
          className="btn btn-outline-secondary btn-sm"
          onClick={() => {
            setPlaying(false);
            setElapsed(0);
          }}
        >
          Restart
        </button>

        <input
          type="range"
          className="form-range flex-grow-1"
          style={{ minWidth: 160, width: "auto" }}
          min={0}
          max={duration}
          step={0.1}
          value={elapsed}
          onChange={(e) => setElapsed(Number(e.target.value))}
          aria-label="Playback position"
        />
        <span style={{ fontVariantNumeric: "tabular-nums", fontSize: 14 }}>
          {formatClock(elapsed)} / {formatClock(duration)}
        </span>
      </div>

      <div className="d-flex flex-wrap align-items-center gap-3 mt-2">
        <select
          className="form-select form-select-sm w-auto"
          value={rate}
          onChange={(e) => setRate(Number(e.target.value))}
          aria-label="Playback speed"
        >
          {[1, 2, 5, 10, 30].map((r) => (
            <option key={r} value={r}>
              {r}x playback
            </option>
          ))}
        </select>

        <select
          className="form-select form-select-sm w-auto"
          value={unit}
          onChange={(e) => setUnit(e.target.value)}
          aria-label="Speed units"
        >
          <option value="mph">mph</option>
          <option value="kmh">km/h</option>
        </select>

        <div className="form-check mb-0">
          <input
            id="follow-marker"
            className="form-check-input"
            type="checkbox"
            checked={follow}
            onChange={(e) => setFollow(e.target.checked)}
          />
          <label htmlFor="follow-marker" className="form-check-label">
            Keep marker centered
          </label>
        </div>

        <div className="d-flex align-items-center gap-2 ms-auto" style={{ fontSize: 13 }}>
          <span>{Math.round(lo * factor)}</span>
          <div style={styles.legendBar} />
          <span>
            {Math.round(hi * factor)} {label}
          </span>
        </div>
      </div>
    </div>
  );
}

export default function SpeedMapAnimation({ points = [], timeUnit = "ms", smoothing = 1 }) {
  const track = useMemo(
    () => prepareTrack(points, timeUnit, smoothing),
    [points, timeUnit, smoothing]
  );

  if (!track) {
    return <p>Need at least two points with a latitude, longitude and time to draw the route.</p>;
  }
  return <Player track={track} />;
}

const styles = {
  hud: {
    position: "absolute",
    top: 12,
    right: 12,
    zIndex: 1000,
    background: "rgba(255,255,255,0.94)",
    borderLeft: "6px solid #888",
    borderRadius: 6,
    padding: "6px 14px",
    display: "flex",
    alignItems: "baseline",
    gap: 6,
    boxShadow: "0 1px 4px rgba(0,0,0,0.25)",
  },
  hudSpeed: { fontSize: 36, fontWeight: 700, lineHeight: 1, fontVariantNumeric: "tabular-nums", minWidth: 56, textAlign: "right" },
  hudUnit: { fontSize: 14, color: "#444" },
  legendBar: {
    width: 120,
    height: 10,
    borderRadius: 5,
    background:
      "linear-gradient(to right, hsl(240,85%,48%), hsl(180,85%,48%), hsl(120,85%,48%), hsl(60,85%,48%), hsl(0,85%,48%))",
  },
};