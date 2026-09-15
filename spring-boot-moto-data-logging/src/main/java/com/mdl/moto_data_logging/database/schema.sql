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
