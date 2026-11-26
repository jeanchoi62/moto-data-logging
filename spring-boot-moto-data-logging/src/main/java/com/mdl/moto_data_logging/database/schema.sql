CREATE TABLE track_days (
    track_day_id SERIAL PRIMARY KEY,
    track_date DATE,
    track VARCHAR(255),
    motorcycle VARCHAR(255)
);

CREATE TABLE sessions (
    session_id SERIAL PRIMARY KEY,
    track_day_id INT,
    CONSTRAINT fk_track_day_id FOREIGN KEY (track_day_id) REFERENCES track_days(track_day_id)
);

CREATE TABLE laps (
    lap_id SERIAL PRIMARY KEY,
    lap_time INT,
    lap_start_time TIME,
    lap_end_time TIME,
    session_id INT,
    CONSTRAINT fk_session_id FOREIGN KEY (session_id) REFERENCES sessions(session_id)
);

CREATE TABLE gps_points (
    id BIGSERIAL PRIMARY KEY,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    recorded_at TIME NOT NULL,
    fk_lap_id BIGINT NOT NULL
        REFERENCES laps(lap_id) ON DELETE CASCADE,
    point_sequence INTEGER NOT NULL,
    CONSTRAINT valid_latitude
        CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT valid_longitude
        CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT unique_lap_point
        UNIQUE (fk_lap_id, point_sequence)
);
