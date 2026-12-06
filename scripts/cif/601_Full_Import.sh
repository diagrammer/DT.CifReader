#!/usr/bin/env bash
set -euo pipefail

export PGHOST="${DT_DB_HOST:?}"
export PGPORT="${DT_DB_PORT:?}"
export PGDATABASE="${DT_DB_NAME:?}"
export PGUSER="${DT_DB_CIF_IMPORTER_USER:?}"

PGPASSWORD="$(cat "${CREDENTIALS_DIRECTORY:?}/db-password")"
export PGPASSWORD

DATA_DIR="${DT_CIF_ROOT:?DT_CIF_ROOT is not set}/FULL"
DB="${DT_DB_NAME:?DT_DB_NAME is not set}"

LOC="$DATA_DIR/loc.csv"
SCHED="$DATA_DIR/schedule.csv"
EVENTS="$DATA_DIR/events.csv"
HD="$DATA_DIR/hd.csv"

for f in "$LOC" "$SCHED" "$EVENTS" "$HD"; do
  [[ -f "$f" ]] || { echo "Missing file: $f" >&2; exit 1; }
done

# Safety check:
# This script requires all target tables to be empty.
# Use the dedicated truncate/reset script before running this import.

check_empty() {
  local table="$1"
  local count

  count="$(psql -d "$DB" -t -A -c "SELECT COUNT(*) FROM $table;")"

  if [[ "$count" -ne 0 ]]; then
    echo "Table $table is not empty (row count: $count)" >&2
    exit 1
  fi
  echo "✅ $table is empty..."
}

echo "🔍 Checking database $DB is empty..."

check_empty "locations.locations"
check_empty "locations.tiplocs_master"
check_empty "locations.tiplocs_versions"
check_empty "schedules.schedules"
check_empty "schedules.station_events"
check_empty "cif_import.station_events_tmp"
check_empty "cif_import.stage_schedules_update"
check_empty "cif_import.stage_station_events_update"

echo "✅ Database is empty — safe to proceed"

RAW_DATE="$(sed -n '2p' "$HD" | cut -d',' -f3)"
[[ "$RAW_DATE" =~ ^[0-9]{6}$ ]] || {
  echo "Invalid extract date in $HD: $RAW_DATE" >&2
  exit 1
}

EXTRACT_DATE="20${RAW_DATE:4:2}-${RAW_DATE:2:2}-${RAW_DATE:0:2}"

TMP_SQL="$(mktemp)"
trap 'rm -f "$TMP_SQL"' EXIT

cat > "$TMP_SQL" <<SQL
\\set ON_ERROR_STOP on
BEGIN;

\\echo '🔹 Clearing existing data'

\\echo '🔹 Loading locations from ${LOC} into locations.locations'
\\copy locations.locations(record_id,tiploc,caps_id,nalco,nlc_check,tps_desc,stanox,pompcp,crs,capri_desc, new_tiploc) FROM '${LOC}' WITH (FORMAT csv, HEADER false)

\\echo '🔹 Populating locations.tiplocs_master from locations.locations'
INSERT INTO locations.tiplocs_master (tiploc)
SELECT DISTINCT l.tiploc
FROM locations.locations l;

\\echo '🔹 Populating locations.tiplocs_versions from locations.locations'
INSERT INTO locations.tiplocs_versions (
    tiploc,
    caps_id,
    nalco,
    nlc_check,
    tps_desc,
    stanox,
    pompcp,
    crs,
    capri_desc,
    new_tiploc,
    valid_from,
    valid_to
)
SELECT
    l.tiploc,
    l.caps_id,
    l.nalco,
    l.nlc_check,
    l.tps_desc,
    l.stanox,
    l.pompcp,
    l.crs,
    l.capri_desc,
    l.new_tiploc,
    DATE '${EXTRACT_DATE}',
    NULL
FROM locations.locations l;

\\echo '🔹 Loading schedules from ${SCHED}'
\\copy schedules.schedules(action,uid,wttid,stp_ind,start_date,end_date,days_run,toc,origin,destination,start_time,end_time,schedule_json) FROM '${SCHED}' WITH (FORMAT csv, HEADER false)

\\echo '🔹 Loading station events into staging table from ${EVENTS}'
\\copy cif_import.station_events_tmp(uid,stp_ind,start_date,leg_no,day_offset,location,wtt_event,pub_event,platform,event_type,pathing,engineering,srt_adjustment,performance) FROM '${EVENTS}' WITH (FORMAT csv, HEADER false)

-- -------------------------------
-- Populate production events
-- -------------------------------
\echo '🔹 Linking station events to schedules'

INSERT INTO schedules.station_events (
    schedule_id,
    leg_no,
    day_offset,
    location,
    wtt_event,
    pub_event,
    platform,
    event_type,
    pathing,
    engineering,
    srt_adjustment,
    performance
)
SELECT
    s.schedule_id,
    e.leg_no,
    e.day_offset,
    e.location,
    e.wtt_event,
    e.pub_event,
    e.platform,
    e.event_type,
    e.pathing,
    e.engineering,
    e.srt_adjustment,
    e.performance
FROM cif_import.station_events_tmp e
JOIN schedules.schedules s
  ON s.uid       = e.uid
 AND s.stp_ind    = e.stp_ind
 AND s.start_date = e.start_date;

\echo '=============================='
\echo '🎉 Timetable DB setup complete'
\echo '=============================='


COMMIT;
SQL

echo "Generated SQL: $TMP_SQL"
psql -d "$DB" -f "$TMP_SQL"
