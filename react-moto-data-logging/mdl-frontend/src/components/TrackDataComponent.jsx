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

// DB rows -> the shape SpeedMapAnimation expects: [{ lat, lng, time }]
const toMapPoints = (rows) =>
    rows.map(p => ({
        lat: p.latitude,
        lng: p.longitude,
        time: timeToSeconds(p.recordedAt),
    }));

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
        // STEP 1: Find sessions belonging to this track day
        const trackDaySessions = sessions.filter(
            session => String(session.trackDayIdFk) === String(trackDayId)
        );

        // STEP 2: Find all laps belonging to those sessions
        const trackDayLaps = trackDaySessions.flatMap(session =>
            laps.filter(
                lap => String(lap.sessionIdFk) === String(session.sessionId)
            )
        );

        // STEP 3: Retrieve GPS points for every lap
        const gpsResponses = await Promise.all(
            trackDayLaps.map(lap =>
                listGpsPointsByLapId(lap.lapId)
            )
        );

        // STEP 4: Combine GPS points from all laps
        const allGpsPoints = gpsResponses.flatMap(response => response.data);

        // STEP 5: Sort points by lap and point sequence
        const sortedGpsPoints = allGpsPoints.sort((a, b) => {
            const lapA = trackDayLaps.findIndex(
                lap => String(lap.lapId) === String(a.lapIdFk)
            );

            const lapB = trackDayLaps.findIndex(
                lap => String(lap.lapId) === String(b.lapIdFk)
            );

            if (lapA !== lapB) return lapA - lapB;

            return Number(a.pointSequence) - Number(b.pointSequence);
        });

        // STEP 6: Convert database records into map points
        const mapPoints = toMapPoints(sortedGpsPoints);

        setGpsByTrackDay(prev => ({
            ...prev,
            [trackDayId]: {
                status: 'done',
                points: mapPoints
            }
        }));

    } catch (error) {
        console.error('Error loading GPS points:', error);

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