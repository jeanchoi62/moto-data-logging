import { useEffect, useMemo, useState } from "react";
import { MapContainer, TileLayer, Polyline, CircleMarker, useMap } from "react-leaflet";
import "leaflet/dist/leaflet.css";

/*
  Setup:  npm install leaflet react-leaflet
          (react-leaflet 4.x for React 18, 5.x for React 19)

  Usage:  <SpeedMapAnimation points={coords} />
          coords = [{ lat: 39.37, lng: -75.07, time: "2026-06-14T14:00:00Z" }, ...]

  `time` can be an ISO string, a Date, or a number. Numbers are read as
  milliseconds by default; pass timeUnit="s" if yours are seconds.
  Speed is worked out from the distance and time between consecutive points.

  Gaps: whenever two consecutive points are more than `gapSeconds` apart
  (default 5 s, e.g. the time between sessions), the track is treated as
  broken there: nothing is drawn across the gap, the gap is excluded from
  the speed color scale, and its duration is removed from the playback
  timeline so the marker jumps straight to the start of the next piece.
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

// Clean the input, find gaps, compute per-segment speed, and group the route into same-color runs
function prepareTrack(points, timeUnit, gapSeconds) {
  const toSec = (t) =>
    typeof t === "number" ? (timeUnit === "s" ? t : t / 1000) : new Date(t).getTime() / 1000;

  const cleaned = (points || [])
    .map((p) => ({ lat: Number(p.lat), lng: Number(p.lng), sec: toSec(p.time) }))
    .filter((p) => Number.isFinite(p.lat) && Number.isFinite(p.lng) && Number.isFinite(p.sec))
    .sort((a, b) => a.sec - b.sec)
    .filter((p, i, arr) => i === 0 || p.sec > arr[i - 1].sec); // drop duplicate timestamps

  if (cleaned.length < 2) return null;

  // Segment i connects point i and point i + 1. It is a gap if the real time between them is too long.
  const segIsGap = [];
  for (let i = 0; i < cleaned.length - 1; i++) {
    segIsGap.push(cleaned[i + 1].sec - cleaned[i].sec > gapSeconds);
  }

  // Playback time `t` skips over gaps: a gap segment takes zero playback time.
  const pts = [{ lat: cleaned[0].lat, lng: cleaned[0].lng, t: 0 }];
  for (let i = 1; i < cleaned.length; i++) {
    const realDt = cleaned[i].sec - cleaned[i - 1].sec;
    pts.push({
      lat: cleaned[i].lat,
      lng: cleaned[i].lng,
      t: pts[i - 1].t + (segIsGap[i - 1] ? 0 : realDt),
    });
  }

  // Speed (m/s) per segment, using real time. Gap segments get null.
  const segSpeed = segIsGap.map((isGap, i) =>
    isGap ? null : haversine(pts[i], pts[i + 1]) / (cleaned[i + 1].sec - cleaned[i].sec)
  );

  const validSpeeds = segSpeed.filter((v) => v !== null);
  if (validSpeeds.length === 0) return null; // every point is isolated, nothing to draw

  // Color scale runs from the 2nd to the 98th percentile (gaps excluded) so one GPS glitch doesn't wash it out
  const sorted = [...validSpeeds].sort((a, b) => a - b);
  const pick = (q) => sorted[Math.min(sorted.length - 1, Math.floor(q * (sorted.length - 1)))];
  const lo = pick(0.02);
  const hi = pick(0.98);
  const range = hi - lo || 1;
  const segBin = segSpeed.map((v) =>
    v === null ? null : Math.max(0, Math.min(N_BINS - 1, Math.floor(((v - lo) / range) * N_BINS)))
  );

  // Merge consecutive segments with the same color into one polyline. A gap always ends a run.
  const runs = [];
  const runOfSeg = [];
  let prevWasGap = true;
  segBin.forEach((bin, i) => {
    if (bin === null) {
      prevWasGap = true;
      runOfSeg.push(Math.max(0, runs.length - 1)); // gap: just point at the nearest run
      return;
    }
    const last = runs[runs.length - 1];
    if (!prevWasGap && last && last.bin === bin) {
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
    prevWasGap = false;
  });

  // Continuous pieces of the route (split at gaps), for the faint "what's coming" line
  const pieces = [];
  let current = [[pts[0].lat, pts[0].lng]];
  for (let i = 0; i < segIsGap.length; i++) {
    if (segIsGap[i]) {
      if (current.length > 1) pieces.push(current);
      current = [[pts[i + 1].lat, pts[i + 1].lng]];
    } else {
      current.push([pts[i + 1].lat, pts[i + 1].lng]);
    }
  }
  if (current.length > 1) pieces.push(current);

  return {
    pts,
    segSpeed,
    segBin,
    runs,
    runOfSeg,
    pieces,
    lo,
    hi,
    duration: pts[pts.length - 1].t,
  };
}

// Index of the segment that contains time t (binary search).
// When several points share the same t (a collapsed gap), this lands on the segment after the gap.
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
  const { pts, segSpeed, segBin, runs, runOfSeg, pieces, lo, hi, duration } = track;

  const [elapsed, setElapsed] = useState(0); // seconds since the first point (gaps removed)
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
  const span = b.t - a.t;
  const f = span > 0 ? Math.min(1, Math.max(0, (elapsed - a.t) / span)) : 0;
  const current = [a.lat + (b.lat - a.lat) * f, a.lng + (b.lng - a.lng) * f];

  // Trail: finished runs never change, so only the run in progress is rebuilt each frame
  const runIdx = runOfSeg[seg];
  const run = runs[runIdx];
  const completedRuns = useMemo(() => runs.slice(0, runIdx), [runs, runIdx]);
  const activeCount = Math.max(0, seg - run.startSeg + 1);
  const activeTrail = [...run.positions.slice(0, activeCount), current];

  const { factor, label } = UNITS[unit];
  const speed = (segSpeed[seg] ?? 0) * factor;
  const speedColor = binColor(segBin[seg] ?? 0);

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

          {/* Faint full route (one line per continuous piece, nothing across gaps) */}
          {pieces.map((positions, i) => (
            <Polyline
              key={`piece-${i}`}
              positions={positions}
              pathOptions={{ color: "#777", weight: 3, opacity: 0.35 }}
            />
          ))}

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

export default function SpeedMapAnimation({ points = [], timeUnit = "ms", gapSeconds = 5 }) {
  const track = useMemo(
    () => prepareTrack(points, timeUnit, gapSeconds),
    [points, timeUnit, gapSeconds]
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