import React, { useEffect, useMemo, useState } from 'react'
import { listTrackDays } from '../services/TrackDayService'
import { listSessions } from '../services/SessionService'
import { listLaps } from '../services/LapService'
import { listGpsPointsByLapId } from '../services/GPSPointsService';
import Table from 'react-bootstrap/Table';
import Form from 'react-bootstrap/Form';
import SpeedMapAnimation from './SpeedMapAnimation';

// Parse "YYYY-MM-DD" as a local date (new Date("2026-03-14") is treated as UTC
// and can land on the previous day in US time zones).
const toDate = (value) =>
    /^\d{4}-\d{2}-\d{2}$/.test(value) ? new Date(`${value}T00:00:00`) : new Date(value);

// Convert a number of seconds to "MM:SS", or "HH:MM:SS" when one hour or more.
const formatLapTime = (value) => {
    const total = Number(value);
    if (value === null || value === undefined || value === '' || Number.isNaN(total)) {
        return value ?? '';
    }
    const rounded = Math.round(total);
    const hours = Math.floor(rounded / 3600);
    const minutes = Math.floor((rounded % 3600) / 60);
    const seconds = rounded % 60;
    const parts = hours >= 1 ? [hours, minutes, seconds] : [minutes, seconds];
    return parts.map(n => String(n).padStart(2, '0')).join(':');
};

// gps_points.recorded_at is a psql "time" column ("09:05:06", or [9,5,6] if the
// backend serializes LocalTime as an array). Convert it to seconds since midnight.
const timeToSeconds = (t) => {
    if (Array.isArray(t)) return (t[0] || 0) * 3600 + (t[1] || 0) * 60 + (t[2] || 0);
    const [h, m, s] = String(t).split(':').map(Number);
    return h * 3600 + m * 60 + (s || 0);
};

// DB rows (already ordered by lap, then point_sequence) -> the shape
// SpeedMapAnimation expects: [{ lat, lng, time }].
//
// The ORDER of the rows is the source of truth. recorded_at is only used to
// work out how much time passes between neighbouring points. If a step is zero
// or negative (times restart on a new lap, overlap between laps, or are out of
// order), it is treated as a 1 second step (the logger is 1 Hz) instead. That
// keeps `time` strictly increasing in row order, so SpeedMapAnimation's own
// sort-by-time can no longer interleave points from different laps.
// Real forward jumps (e.g. the wait between sessions) are kept, and
// SpeedMapAnimation collapses them via its gapSeconds handling.
const NOMINAL_STEP_SECONDS = 1;

const toMapPoints = (rows) => {
    let t = 0;
    let prevRaw = null;
    return rows.map(p => {
        const raw = timeToSeconds(p.recordedAt);
        if (prevRaw !== null) {
            const dt = raw - prevRaw;
            t += dt > 0 ? dt : NOMINAL_STEP_SECONDS;
        }
        prevRaw = raw;
        return { lat: p.latitude, lng: p.longitude, time: t };
    });
};

const TrackDataComponent = () => {

    const [trackDays, setTrackDays] = useState([])
    const [sessions, setSessions] = useState([])
    const [laps, setLaps] = useState([])

    useEffect(() => {
        listTrackDays().then(r => setTrackDays(r.data)).catch(console.error)
        listSessions().then(r => setSessions(r.data)).catch(console.error)
        listLaps().then(r => setLaps(r.data)).catch(console.error)
    }, [])

    // GPS points are loaded from psql only when a track day is expanded, then cached.
    // { [trackDayId]: { status: 'loading' | 'done' | 'error', points: [...] } }
    const [gpsByTrackDay, setGpsByTrackDay] = useState({})


const loadGps = async (trackDayId) => {
    if (gpsByTrackDay[trackDayId]) return;

    setGpsByTrackDay(prev => ({
        ...prev,
        [trackDayId]: { status: 'loading', points: [] }
    }));

    try {
        // 1. Find sessions belonging to this track day
        const trackDaySessions = sessions.filter(
            session => String(session.trackDayIdFk) === String(trackDayId)
        );

        console.log("Track day ID:", trackDayId);
        console.log("Sessions:", trackDaySessions);

        // 2. Find laps belonging to those sessions
        const trackDayLaps = trackDaySessions.flatMap(session =>
            laps.filter(
                lap => String(lap.sessionIdFk) === String(session.sessionId)
            )
        );

        // 3. Sort laps using their actual database start times
        const sortedLaps = [...trackDayLaps].sort(
            (a, b) =>
                timeToSeconds(a.lapStartTime) -
                timeToSeconds(b.lapStartTime)
        );

        console.log("Laps:", sortedLaps);


// STEP 3: Retrieve GPS points for every lap and identify failures

console.log("Track day ID:", trackDayId);
console.log("Sessions found:", trackDaySessions);
console.log("Laps found:", trackDayLaps.map(lap => lap.lapId));

const gpsResults = await Promise.allSettled(
    trackDayLaps.map(async lap => {
        try {
            const response = await listGpsPointsByLapId(lap.lapId);

            console.log(
                `Lap ${lap.lapId}:`,
                response.status,
                response.data?.length,
                "GPS points"
            );

            return {
                lapId: lap.lapId,
                points: response.data
            };

        } catch (error) {
            console.error(
                `FAILED GPS REQUEST FOR LAP ${lap.lapId}`,
                {
                    message: error.message,
                    status: error.response?.status,
                    response: error.response?.data,
                    url: error.config?.url
                }
            );

            throw error;
        }
    })
);

// Find failed requests
const failures = gpsResults.filter(
    result => result.status === 'rejected'
);

if (failures.length > 0) {
    throw new Error(
        `${failures.length} GPS requests failed. Check browser console.`
    );
}

// Extract successful responses
const gpsResponses = gpsResults.map(
    result => result.value
);

// Continue with your existing GPS processing
const sortedGpsPoints = gpsResponses.flatMap(response =>
    [...response.points].sort(
        (a, b) =>
            Number(a.pointSequence) - Number(b.pointSequence)
    )
);

console.log("TOTAL GPS POINTS:", sortedGpsPoints.length);


        console.log("Total GPS points:", sortedGpsPoints.length);
        console.log("First GPS point:", sortedGpsPoints[0]);
        console.log("Last GPS point:", sortedGpsPoints.at(-1));

        // 6. Convert GPS records into animation points
        const mapPoints = toMapPoints(sortedGpsPoints);

        console.log("Map points:", mapPoints.length);

        if (mapPoints.length < 2) {
            throw new Error("Insufficient GPS points for map animation");
        }

        setGpsByTrackDay(prev => ({
            ...prev,
            [trackDayId]: {
                status: 'done',
                points: mapPoints
            }
        }));

    } catch (error) {
        console.error("Error loading GPS points:", error);

        setGpsByTrackDay(prev => ({
            ...prev,
            [trackDayId]: {
                status: 'error',
                points: []
            }
        }));
    }
};


    const [expandedRowId, setExpandedRowId] = useState(null);

    const toggleSection = (id) => {
        const opening = expandedRowId !== id;
        setExpandedRowId(opening ? id : null);
        if (opening) loadGps(id);
    };

    // First dropdown: "date" | "track" | "motorcycle"
    const [viewBy, setViewBy] = useState('date');
    const [dateOrder, setDateOrder] = useState('newest');
    const [filterValue, setFilterValue] = useState('');

    const handleViewByChange = (e) => {
        setViewBy(e.target.value);
        setFilterValue('');
    };

    const trackOptions = useMemo(
        () => [...new Set(trackDays.map(t => t.track).filter(Boolean))].sort((a, b) => a.localeCompare(b)),
        [trackDays]
    );
    const motorcycleOptions = useMemo(
        () => [...new Set(trackDays.map(t => t.motorcycle).filter(Boolean))].sort((a, b) => a.localeCompare(b)),
        [trackDays]
    );

    const visibleTrackDays = useMemo(() => {
        let rows = trackDays;
        if (viewBy === 'track' && filterValue) {
            rows = rows.filter(t => t.track === filterValue);
        } else if (viewBy === 'motorcycle' && filterValue) {
            rows = rows.filter(t => t.motorcycle === filterValue);
        }

        const direction = dateOrder === 'newest' ? -1 : 1;
        return [...rows].sort((a, b) => {
            if (!a.trackDate && !b.trackDate) return 0;
            if (!a.trackDate) return 1;
            if (!b.trackDate) return -1;
            return (toDate(a.trackDate) - toDate(b.trackDate)) * direction;
        });
    }, [trackDays, viewBy, filterValue, dateOrder]);

    const sessionsForDay = (trackDayId) =>
        sessions.filter(session => session.trackDayIdFk === trackDayId);

    const lapsForSession = (sessionId) =>
        laps.filter(lap => lap.sessionIdFk === sessionId);

    const totalLapsForDay = (trackDayId) =>
        sessionsForDay(trackDayId).reduce((sum, s) => sum + lapsForSession(s.sessionId).length, 0);

    // The map area for an expanded track day
    const renderMap = (trackDayId) => {
        const gps = gpsByTrackDay[trackDayId];
        if (!gps || gps.status === 'loading') return <p>Loading GPS data...</p>;
        if (gps.status === 'error') return <p>Could not load GPS data for this track day.</p>;
        if (gps.points.length < 2) return <p>No GPS data recorded for this track day.</p>;
        return (
            <SpeedMapAnimation
                key={trackDayId}
                points={gps.points}
                timeUnit="s"
            />
        );
    };

    return (
        <section className='container'>
            <h1 className='text-center gap-2 mt-5'> Track Day History</h1>
            <Form.Group className='d-flex align-items-center gap-2 mb-3'>
                <Form.Label htmlFor='view-by' className='mb-0'>View by</Form.Label>
                <Form.Select
                    id='view-by'
                    size='sm'
                    className='w-auto'
                    value={viewBy}
                    onChange={handleViewByChange}
                >
                    <option value='date'>Track Date</option>
                    <option value='track'>Track</option>
                    <option value='motorcycle'>Motorcycle</option>
                </Form.Select>

                {viewBy === 'date' && (
                    <Form.Select
                        aria-label='Sort track dates'
                        size='sm'
                        className='w-auto'
                        value={dateOrder}
                        onChange={(e) => setDateOrder(e.target.value)}
                    >
                        <option value='newest'>Newest first</option>
                        <option value='oldest'>Oldest first</option>
                    </Form.Select>
                )}

                {viewBy === 'track' && (
                    <Form.Select
                        aria-label='Select a track'
                        size='sm'
                        className='w-auto'
                        value={filterValue}
                        onChange={(e) => setFilterValue(e.target.value)}
                    >
                        <option value=''>All tracks</option>
                        {trackOptions.map(name => (
                            <option key={name} value={name}>{name}</option>
                        ))}
                    </Form.Select>
                )}

                {viewBy === 'motorcycle' && (
                    <Form.Select
                        aria-label='Select a motorcycle'
                        size='sm'
                        className='w-auto'
                        value={filterValue}
                        onChange={(e) => setFilterValue(e.target.value)}
                    >
                        <option value=''>All motorcycles</option>
                        {motorcycleOptions.map(name => (
                            <option key={name} value={name}>{name}</option>
                        ))}
                    </Form.Select>
                )}
            </Form.Group>

            <Table hover className='table table-striped table-bordered'>
                <thead>
                    <tr>
                        <th>Track Date</th>
                        <th>Track</th>
                        <th>Motorcycle</th>
                        <th># Sessions</th>
                        <th>Total # Laps</th>
                    </tr>
                </thead>
                <tbody>
                    {visibleTrackDays.map(track => (
                        <React.Fragment key={track.trackDayId}>
                            <tr
                                onClick={() => toggleSection(track.trackDayId)}
                                style={{ cursor: 'pointer' }}
                            >
                                <td>{track.trackDate}</td>
                                <td>{track.track}</td>
                                <td>{track.motorcycle}</td>
                                <td>{sessionsForDay(track.trackDayId).length}</td>
                                <td>{totalLapsForDay(track.trackDayId)}</td>
                            </tr>

                            {expandedRowId === track.trackDayId && (
                                <tr>
                                    <td colSpan={5}>
                                        <p className='text-center'>{track.motorcycle}</p>
                                        <div className='d-flex flex-row flex-wrap justify-content-around align-items-start gap-3'>

                                            {/* Sessions, each with its laps */}
                                            <div>
                                                {sessionsForDay(track.trackDayId).map((session, sIndex) => (
                                                    <div key={session.sessionId} className='mb-3'>
                                                        <strong>Session {sIndex + 1}</strong>
                                                        <table className='table table-sm table-bordered w-auto mt-1'>
                                                            <thead>
                                                                <tr>
                                                                    <th>Lap #</th>
                                                                    <th>Lap Time</th>
                                                                </tr>
                                                            </thead>
                                                            <tbody>
                                                                {lapsForSession(session.sessionId).map((lap, lIndex) => (
                                                                    <tr key={lap.lapId}>
                                                                        <td>{lIndex + 1}</td>
                                                                        <td>{formatLapTime(lap.lapTime)}</td>
                                                                    </tr>
                                                                ))}
                                                            </tbody>
                                                        </table>
                                                    </div>
                                                ))}
                                            </div>

                                            {/* Speed map built from psql gps_points */}
                                            <div>
                                                {renderMap(track.trackDayId)}
                                            </div>
                                        </div>
                                    </td>
                                </tr>
                            )}
                        </React.Fragment>
                    ))}
                </tbody>
            </Table>
        </section>
    )
}

export default TrackDataComponent