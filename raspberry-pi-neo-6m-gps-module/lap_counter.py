#!/usr/bin/env python3
"""
Lap counter: count laps and time each one from GPS points.

Input: one point per line, as   latitude longitude time
       (separated by spaces and/or commas). Time can be HH:MM:SS, an ISO
       date-time, or a Unix timestamp.

Run:   python lap_counter.py                 (reads output.txt in the current folder)
       python lap_counter.py other_file.txt  (reads a different file)

How it works
  1. Clean the data: drop no-fix points (latitude or longitude of exactly 0),
     duplicate timestamps, and GPS "teleports".
  2. Keep only the moving parts of the track (slower than --min-speed is treated
     as standing still) and re-space them every 2 m so tracks can be compared.
  3. Find the lap path: any stretch that the car drives again, in the same
     direction, at least --min-lap-length meters of driving later. This needs
     at least two trips around, and it leaves out the drive to the start
     (the pit exit and the pit entry run in opposite directions).
  4. Find the start point: where the car first joins the lap path.
  5. Lap k ends each time the car crosses a line through the start point, going
     the same way as the lap path. Anything before the first lap or after the
     last crossing is not counted.
"""

import argparse
import math
import re
import statistics
import sys
from collections import defaultdict
from datetime import datetime

EARTH_RADIUS = 6371000.0
TIME_OF_DAY = re.compile(r"^(\d{1,2}):(\d{2})(?::(\d{2}(?:\.\d+)?))?$")
STEP = 2.0  # meters between resampled points


class LapError(Exception):
    """Raised when the data can't be turned into laps."""


class Sample:
    __slots__ = ("x", "y", "t", "s", "run", "hx", "hy")

    def __init__(self, x, y, t, s, run):
        self.x, self.y, self.t, self.s, self.run = x, y, t, s, run
        self.hx = self.hy = None  # unit vector of travel direction


# --------------------------------------------------------------------------
# 1. Reading and cleaning
# --------------------------------------------------------------------------
def parse_points(lines):
    """Turn text lines into (lat, lng, seconds) tuples. Returns (points, skipped)."""
    points, skipped = [], 0
    day_offset, prev_tod = 0.0, None
    for raw in lines:
        raw = raw.strip()
        if not raw or raw.startswith("#"):
            continue
        parts = [p for p in re.split(r"[,\s;]+", raw) if p]
        if len(parts) < 3:
            skipped += 1
            continue
        try:
            lat, lng = float(parts[0]), float(parts[1])
        except ValueError:
            skipped += 1  # header line or junk
            continue

        text = " ".join(parts[2:])
        match = TIME_OF_DAY.match(text)
        if match:
            tod = int(match[1]) * 3600 + int(match[2]) * 60 + float(match[3] or 0)
            if prev_tod is not None and tod < prev_tod - 43200:
                day_offset += 86400  # clock went past midnight
            prev_tod = tod
            seconds = tod + day_offset
        else:
            try:
                seconds = float(text)
                if seconds > 1e11:  # milliseconds
                    seconds /= 1000.0
            except ValueError:
                try:
                    seconds = datetime.fromisoformat(text.replace("Z", "+00:00")).timestamp()
                except ValueError:
                    skipped += 1
                    continue
        points.append((lat, lng, seconds))
    return points, skipped


def clean_points(points, max_speed):
    """Drop bad points and convert to local meters. Returns (track, origin, stats)."""
    stats = {"no_fix": 0, "duplicate_time": 0, "teleport": 0}
    valid = []
    for lat, lng, t in points:
        # A latitude or longitude of exactly 0 is how many loggers report "no GPS fix"
        if abs(lat) > 90 or abs(lng) > 180 or lat == 0 or lng == 0:
            stats["no_fix"] += 1
        else:
            valid.append((lat, lng, t))
    valid.sort(key=lambda p: p[2])
    if len(valid) < 2:
        raise LapError("Not enough valid points.")

    lat0, lng0 = valid[0][0], valid[0][1]
    cos0 = math.cos(math.radians(lat0))
    track = []
    for lat, lng, t in valid:
        x = math.radians(lng - lng0) * EARTH_RADIUS * cos0
        y = math.radians(lat - lat0) * EARTH_RADIUS
        if track:
            px, py, pt = track[-1]
            if t <= pt:
                stats["duplicate_time"] += 1
                continue
            if math.hypot(x - px, y - py) / (t - pt) > max_speed:
                stats["teleport"] += 1
                continue
        track.append((x, y, t))
    return track, (lat0, lng0), stats


def to_lat_lng(x, y, origin):
    lat0, lng0 = origin
    lat = lat0 + math.degrees(y / EARTH_RADIUS)
    lng = lng0 + math.degrees(x / (EARTH_RADIUS * math.cos(math.radians(lat0))))
    return lat, lng


# --------------------------------------------------------------------------
# 2. Resampling the moving parts
# --------------------------------------------------------------------------
def resample(track, min_speed):
    """Re-space the moving parts of the track every STEP meters."""
    samples = []
    s_total = 0.0
    since_last = 0.0
    run = -1
    moving = False
    for (x0, y0, t0), (x1, y1, t1) in zip(track, track[1:]):
        d = math.hypot(x1 - x0, y1 - y0)
        dt = t1 - t0
        if dt <= 0 or d / dt < min_speed:
            moving = False  # standing still (or GPS jitter): break the run
            continue
        if not moving:
            run += 1
            samples.append(Sample(x0, y0, t0, s_total, run))
            since_last = 0.0
            moving = True
        pos = STEP - since_last
        while pos <= d:
            f = pos / d
            samples.append(Sample(x0 + f * (x1 - x0), y0 + f * (y1 - y0), t0 + f * dt, s_total + pos, run))
            pos += STEP
        since_last = d - (pos - STEP)
        s_total += d
    if len(samples) < 20:
        raise LapError("Not enough movement in the data to find laps.")
    return samples


def add_headings(samples, window=8):
    """Give each sample a unit direction-of-travel vector (within its run)."""
    n = len(samples)
    i = 0
    while i < n:
        j = i
        while j + 1 < n and samples[j + 1].run == samples[i].run:
            j += 1
        for k in range(i, j + 1):
            lo, hi = max(i, k - window), min(j, k + window)
            if hi - lo < 4:
                continue
            dx, dy = samples[hi].x - samples[lo].x, samples[hi].y - samples[lo].y
            length = math.hypot(dx, dy)
            if length > 1e-6:
                samples[k].hx, samples[k].hy = dx / length, dy / length
        i = j + 1


def build_grid(samples, indices, cell):
    grid = defaultdict(list)
    for i in indices:
        grid[(math.floor(samples[i].x / cell), math.floor(samples[i].y / cell))].append(i)
    return grid


def neighbours(grid, x, y, cell):
    cx, cy = math.floor(x / cell), math.floor(y / cell)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            yield from grid.get((cx + dx, cy + dy), ())


# --------------------------------------------------------------------------
# 3. Finding the lap path
# --------------------------------------------------------------------------
def find_lap_path(samples, tol, min_lap_length, max_angle=60.0):
    """Flag samples that the car drives over again, in the same direction."""
    cos_limit = math.cos(math.radians(max_angle))
    grid = build_grid(samples, range(len(samples)), tol)
    flags = [False] * len(samples)
    for i, a in enumerate(samples):
        if a.hx is None:
            continue
        for j in neighbours(grid, a.x, a.y, tol):
            if j <= i:
                continue
            b = samples[j]
            if b.hx is None or b.s - a.s < min_lap_length:
                continue
            if math.hypot(a.x - b.x, a.y - b.y) > tol:
                continue
            if a.hx * b.hx + a.hy * b.hy < cos_limit:
                continue
            flags[i] = flags[j] = True
    return tidy_flags(flags)


def tidy_flags(flags, max_gap=6, min_run=12):
    """Fill tiny holes and drop tiny specks in the lap-path flags."""
    f, n = list(flags), len(flags)
    i = 0
    while i < n:  # fill holes
        if not f[i]:
            j = i
            while j < n and not f[j]:
                j += 1
            if i > 0 and j < n and j - i <= max_gap:
                f[i:j] = [True] * (j - i)
            i = j
        else:
            i += 1
    i = 0
    while i < n:  # drop specks
        if f[i]:
            j = i
            while j < n and f[j]:
                j += 1
            if j - i < min_run:
                f[i:j] = [False] * (j - i)
            i = j
        else:
            i += 1
    return f


# --------------------------------------------------------------------------
# 4 + 5. Start point and lap crossings
# --------------------------------------------------------------------------
def find_laps(samples, flags, tol, min_lap_length):
    path_idx = [i for i, f in enumerate(flags) if f]
    if len(path_idx) * STEP < min_lap_length:
        raise LapError(
            "Couldn't find a lap path. The car needs to go around the same path at "
            "least twice (try a smaller --min-lap-length or larger --tolerance)."
        )
    path_grid = build_grid(samples, path_idx, tol)

    def distance_to_path(sm):
        best = None
        for j in neighbours(path_grid, sm.x, sm.y, tol):
            d = math.hypot(sm.x - samples[j].x, sm.y - samples[j].y)
            if best is None or d < best[0]:
                best = (d, j)
        return best

    # Start point: walk back from the first lap-path sample while still next to the path
    k = path_idx[0]
    while k > 0 and samples[k - 1].run == samples[k].run:
        hit = distance_to_path(samples[k - 1])
        if hit is None or hit[0] > tol:
            break
        k -= 1
    start = samples[k]

    # Direction of the lap path at the start point. The drive onto the track can
    # head a different way, so use the later passes (a lap or more further on).
    vx = vy = 0.0
    for j in neighbours(path_grid, start.x, start.y, tol):
        sm = samples[j]
        if (sm.hx is not None and abs(sm.s - start.s) >= min_lap_length
                and math.hypot(sm.x - start.x, sm.y - start.y) <= tol):
            vx += sm.hx
            vy += sm.hy
    if math.hypot(vx, vy) < 1e-6:
        ref = samples[distance_to_path(start)[1]]
        vx, vy = ref.hx, ref.hy
    norm = math.hypot(vx, vy)
    hx, hy = vx / norm, vy / norm
    nx, ny = -hy, hx  # sideways direction
    half_width = 2 * tol

    crossings = []
    for p, q in zip(samples[k:], samples[k + 1:]):
        dp = (p.x - start.x) * hx + (p.y - start.y) * hy
        dq = (q.x - start.x) * hx + (q.y - start.y) * hy
        if not (dp < 0 <= dq):
            continue  # not crossing the start line in the lap direction
        f = -dp / (dq - dp)
        cx, cy = p.x + f * (q.x - p.x), p.y + f * (q.y - p.y)
        if abs((cx - start.x) * nx + (cy - start.y) * ny) > half_width:
            continue  # crossed the line's extension, not the track
        crossings.append((p.t + f * (q.t - p.t), p.s + f * (q.s - p.s)))

    # Lap 1 begins the first time the car crosses the line right after joining the
    # path, so every lap is timed from the same line. If it never does, use the
    # point where it joined.
    if crossings and crossings[0][1] - start.s < min_lap_length:
        events = [crossings[0]]
    else:
        events = [(start.t, start.s)]
    for t, s in crossings:
        if s - events[-1][1] >= min_lap_length:  # closer than that is wobble, not a new lap
            events.append((t, s))
    return start, events


# --------------------------------------------------------------------------
# Putting it together
# --------------------------------------------------------------------------
def analyze(points, tolerance=12.0, min_lap_length=200.0, min_speed=2.0, max_speed=150.0):
    track, origin, stats = clean_points(points, max_speed)
    samples = resample(track, min_speed)
    add_headings(samples)
    flags = find_lap_path(samples, tolerance, min_lap_length)
    start, events = find_laps(samples, flags, tolerance, min_lap_length)

    laps = []
    for n, ((t0, s0), (t1, s1)) in enumerate(zip(events, events[1:]), start=1):
        laps.append({"lap": n, "start": t0, "end": t1, "time": t1 - t0, "length": s1 - s0})
    return {
        "laps": laps,
        "start_point": to_lat_lng(start.x, start.y, origin),
        "data_start": track[0][2],
        "data_end": track[-1][2],
        "stats": stats,
        "lap_path_points": sum(flags),
    }


def clock(seconds):
    s = int(round(seconds)) % 86400
    return f"{s // 3600:02d}:{s % 3600 // 60:02d}:{s % 60:02d}"


def mmss(seconds):
    m, s = divmod(seconds, 60)
    return f"{int(m)}:{s:04.1f}"


def print_report(result, skipped_lines=0):
    laps = result["laps"]
    stats = result["stats"]
    lat, lng = result["start_point"]

    print()
    if not laps:
        print("The lap path was found, but the car never completed a full lap of it.")
        return
    print(f"Start point: {lat:.6f}, {lng:.6f}")
    print()
    print(f"{'Lap':>4}  {'Lap time':>9}  {'Start':>8}  {'End':>8}")
    best = min(laps, key=lambda l: l["time"])
    for lap in laps:
        mark = "  <- fastest" if lap is best and len(laps) > 1 else ""
        print(f"{lap['lap']:>4}  {mmss(lap['time']):>9}  {clock(lap['start']):>8}  {clock(lap['end']):>8}{mark}")

    times = [l["time"] for l in laps]
    print()
    print(f"Laps completed: {len(laps)}")
    print(f"Total lap time: {mmss(sum(times))}   Average: {mmss(statistics.mean(times))}   "
          f"Lap length: about {statistics.median(l['length'] for l in laps):.0f} m")
    print()
    first, last = laps[0]["start"], laps[-1]["end"]
    print("Not counted:")
    print(f"  {clock(result['data_start'])} - {clock(first)}  getting to the start point")
    if result["data_end"] - last > 1:
        print(f"  {clock(last)} - {clock(result['data_end'])}  after the last lap (leaving the lap path)")

    notes = []
    if stats["no_fix"]:
        notes.append(f"{stats['no_fix']} no-fix points (0.0 coordinates)")
    if stats["teleport"]:
        notes.append(f"{stats['teleport']} GPS jumps")
    if stats["duplicate_time"]:
        notes.append(f"{stats['duplicate_time']} duplicate timestamps")
    if skipped_lines:
        notes.append(f"{skipped_lines} unreadable lines")
    if notes:
        print()
        print("Ignored: " + ", ".join(notes) + ".")


def read_input(path):
    try:
        with open(path, encoding="utf-8-sig") as fh:
            return fh.read().splitlines()
    except FileNotFoundError:
        sys.exit(f"Couldn't find '{path}'. Put your data in a file with that name "
                 "in the folder you're running from.")


def main():
    ap = argparse.ArgumentParser(description="Count laps and lap times from GPS points.")
    ap.add_argument("file", nargs="?", default="output.txt",
                    help="text file with 'latitude longitude time' on each line (default: output.txt)")
    ap.add_argument("--tolerance", type=float, default=12.0,
                    help="meters two passes can differ and still count as the same path (default 12)")
    ap.add_argument("--min-lap-length", type=float, default=200.0,
                    help="shortest lap in meters; shorter loops aren't counted (default 200)")
    ap.add_argument("--min-speed", type=float, default=2.0,
                    help="m/s below which the car counts as standing still (default 2)")
    ap.add_argument("--max-speed", type=float, default=150.0,
                    help="m/s above which a jump between points is treated as a GPS glitch (default 150)")
    args = ap.parse_args()

    points, skipped = parse_points(read_input(args.file))
    if not points:
        sys.exit("No readable data. Each line should look like:  40.5473 -74.3686 16:16:06")
    try:
        result = analyze(points, args.tolerance, args.min_lap_length, args.min_speed, args.max_speed)
    except LapError as err:
        sys.exit(f"Error: {err}")
    print_report(result, skipped)


if __name__ == "__main__":
    main()
