\echo '====================================='
\echo '📦 Starting schedules schema DB setup'
\echo '====================================='

\set ON_ERROR_STOP on

BEGIN;

-- -------------------------------
-- ENUM types
-- -------------------------------
\echo '🔹 Creating ENUM types'

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'stp_type'
          AND n.nspname = 'schedules'
    ) THEN
        CREATE TYPE schedules.stp_type AS ENUM ('P','O','N','C');
    END IF;
END$$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'station_event'
          AND n.nspname = 'schedules'
    ) THEN
         CREATE TYPE schedules.station_event AS ENUM ('A','D','P','O','T');
    END IF;
END$$;

-- -------------------------------
-- Tables
-- -------------------------------
\echo '🔹 Creating tables'

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE IF NOT EXISTS schedules.timetables(
	timetable_id SERIAL PRIMARY KEY,
	timetable_name varchar(20) NOT NULL,
	start_date date NOT NULL,
	end_date date NOT NULL,
    CONSTRAINT uq_timetable_name UNIQUE (timetable_name),
    CONSTRAINT chk_timetable_dates CHECK (end_date > start_date),
	CONSTRAINT ex_timetables_no_overlap
	EXCLUDE USING gist (
	    daterange(start_date, end_date, '[]') WITH &&
	)
);

CREATE TABLE IF NOT EXISTS schedules.schedules (
    action        CHAR(1) NOT NULL,   -- 'N' new, 'R' revise, 'D' delete
    schedule_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    uid         CHAR(6) NOT NULL,
    wttid       CHAR(4),
    stp_ind      schedules.stp_type NOT NULL,
    start_date   DATE NOT NULL,
    end_date     DATE NOT NULL,
    days_run     SMALLINT,
    toc         CHAR(2),
    origin      VARCHAR(7) REFERENCES locations.tiplocs_master(tiploc),
    destination VARCHAR(7) REFERENCES locations.tiplocs_master(tiploc),
    start_time   TIME,
    end_time     TIME,
    schedule_json JSONB,
    CONSTRAINT schedules_nk UNIQUE (uid, stp_ind, start_date)
);

CREATE TABLE IF NOT EXISTS schedules.station_events (
    event_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    schedule_id BIGINT REFERENCES schedules.schedules(schedule_id) ON DELETE CASCADE,
    leg_no       SMALLINT,
    day_offset   SMALLINT,
    location    VARCHAR(7) REFERENCES locations.tiplocs_master(tiploc),
    wtt_event    TIME,
    pub_event    TIME,
    platform    VARCHAR(3),
    event_type   schedules.station_event,
    pathing     SMALLINT,
    engineering SMALLINT,
    srt_adjustment SMALLINT,
    performance SMALLINT
);

-- -------------------------------
-- Views
-- -------------------------------
\echo '🔹 Creating station_lineup view'

CREATE OR REPLACE VIEW schedules.station_lineup AS
SELECT
    s.schedule_id,
    e.leg_no,
    s.uid,
    s.wttid,
    s.stp_ind,
    s.toc,
    s.start_time,
    s.origin,
    s.destination,
    s.end_time,
    e.location,
    e.platform,
    e.wtt_event,
    e.pub_event,
    e.pathing,
    e.engineering,
    e.srt_adjustment,
    e.performance,
    e.event_type,
    s.start_date,
    s.end_date,
    s.days_run,
    e.day_offset
FROM schedules.schedules s
JOIN schedules.station_events e
  ON e.schedule_id = s.schedule_id;

-- Speeds look up for LTP schedules (will add O, N and C schedules next)
CREATE INDEX IF NOT EXISTS idx_schedules_active_lookup
ON schedules.schedules (wttid, toc, start_date, end_date)
WHERE stp_ind = 'P'::schedules.stp_type;
COMMIT;
