\echo '=============================='
\echo '📦 Starting app schema DB setup'
\echo '=============================='

\set ON_ERROR_STOP on

-- -------------------------------
-- ENUM types
-- -------------------------------
\echo '🔹 Creating ENUM types'

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'update_file_status') THEN
        CREATE TYPE cif_import.update_file_status AS ENUM ('PARSED','APPLYING','APPLIED','FAILED');
    END IF;
END$$;

-- -------------------------------
-- Tables
-- -------------------------------
\echo '🔹 Creating tables'

-- CIF Full Import staging table
CREATE TABLE IF NOT EXISTS cif_import.station_events_tmp (
    uid        CHAR(6),
    start_date  DATE,
    stp_ind     schedules.stp_type,
    leg_no      SMALLINT,
    day_offset  SMALLINT,
    location   VARCHAR(7),
    wtt_event   TIME,
    pub_event   TIME,
    platform   VARCHAR(3),
    event_type  schedules.station_event,
    pathing     SMALLINT,
    engineering SMALLINT,
    srt_adjustment SMALLINT,
    performance SMALLINT
);

-- CIF Update Staging Import Tables
CREATE TABLE IF NOT EXISTS cif_import.stage_schedules_update (
  action        CHAR(1) NOT NULL,   -- 'N' new, 'R' revise, 'D' delete
  uid           CHAR(6) NOT NULL,
  wttid         CHAR(4),
  stp_ind       schedules.stp_type NOT NULL,
  start_date    DATE NOT NULL,
  end_date      DATE,
  days_run      SMALLINT,
  toc           CHAR(2),
  origin        VARCHAR(7),
  destination   VARCHAR(7),
  start_time    TIME,
  end_time      TIME,
  schedule_json JSONB
);

CREATE TABLE IF NOT EXISTS cif_import.stage_station_events_update (
  uid            CHAR(6) NOT NULL,
  stp_ind        schedules.stp_type NOT NULL,
  start_date     DATE NOT NULL,
  leg_no         SMALLINT,
  day_offset     SMALLINT,
  location       VARCHAR(7),
  wtt_event      TIME,
  pub_event      TIME,
  platform       VARCHAR(3),
  event_type     schedules.station_event,
  pathing        SMALLINT,
  engineering    SMALLINT,
  srt_adjustment SMALLINT,
  performance    SMALLINT
);

CREATE TABLE IF NOT EXISTS cif_import.stage_schedules_delete (
  action     CHAR(1) NOT NULL,      -- should always be 'D'
  uid        CHAR(6) NOT NULL,
  stp_ind    schedules.stp_type NOT NULL,
  start_date DATE NOT NULL
);

-- Import Auditing tables

CREATE TABLE IF NOT EXISTS cif_import.import_audit (
    audit_id BIGSERIAL PRIMARY KEY,
    filename TEXT NOT NULL,
    file_hash TEXT NOT NULL UNIQUE,
    update_ind CHAR(1),
    imported_at TIMESTAMP NOT NULL DEFAULT now(),
    station_events INTEGER,
    new_locations INTEGER,
    amended_locations INTEGER,
    deleted_locations INTEGER,
    last_file_reference CHAR(7),
    current_file_reference CHAR(7),
    extract_date DATE,
    extract_time TIME,
    failure_stage TEXT,
    failure_message TEXT,
    failed_at TIMESTAMPTZ,
    status cif_import.update_file_status,
    report_json JSONB
);


-- -------------------------------
-- Indexes
-- -------------------------------
\echo '🔹 Creating Indexes'

CREATE INDEX IF NOT EXISTS stage_schedules_delete_nk_idx
ON cif_import.stage_schedules_delete(uid, stp_ind, start_date);

-- Speeds joins from staging to schedules + other key lookups
CREATE INDEX IF NOT EXISTS stage_schedules_update_nk_idx
ON cif_import.stage_schedules_update(uid, stp_ind, start_date);

CREATE INDEX IF NOT EXISTS stage_station_events_update_nk_idx
ON cif_import.stage_station_events_update(uid, stp_ind, start_date);

-- Speeds delete/replace events by schedule_id
CREATE INDEX IF NOT EXISTS station_events_schedule_id_idx
ON schedules.station_events(schedule_id);
