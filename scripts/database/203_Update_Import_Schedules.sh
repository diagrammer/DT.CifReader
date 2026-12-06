#!/usr/bin/env bash
set -euo pipefail

CIF_UPDATE_DIR="${1:?Usage: $0 /path/to/UPDATES}"


SCHED="$CIF_UPDATE_DIR/schedule.csv"
SCHED_DELETE="$CIF_UPDATE_DIR/schedule.delete.csv"
EVENTS="$CIF_UPDATE_DIR/events.csv"

for f in "$SCHED" "$EVENTS" "$SCHED_DELETE"; do
  [[ -f "$f" ]] || { echo "Missing file: $f" >&2; exit 1; }
done

tmp_sql="$(mktemp)"
trap 'rm -f "$tmp_sql"' EXIT

cat > "$tmp_sql" <<SQL  
\echo '=============================='
\echo '📦 Starting DB Update Process'
\echo '=============================='

\set ON_ERROR_STOP on

\echo '🔹 Clearing existing data'

TRUNCATE cif_import.stage_schedules_update, 
cif_import.stage_schedules_delete, 
cif_import.stage_station_events_update 
RESTART IDENTITY;

-- -------------------------------
-- CSV loads
-- -------------------------------
SQL

if [[ -s "$SCHED" ]]; then
  cat >> "$tmp_sql" <<SQL
\echo '🔹 Loading schedule updates'
\copy cif_import.stage_schedules_update(action,uid,wttid,stp_ind,start_date,end_date,days_run,toc,origin,destination,start_time,end_time,schedule_json) FROM '${SCHED}' WITH (FORMAT csv, HEADER false);
SQL
fi

if [[ -s "$SCHED_DELETE" ]]; then
  cat >> "$tmp_sql" <<SQL
\echo '🔹 Loading schedule deletions'
\copy cif_import.stage_schedules_delete(action,uid,stp_ind,start_date) FROM '${SCHED_DELETE}' WITH (FORMAT csv, HEADER false);
SQL
fi

if [[ -s "$EVENTS" ]]; then
  cat >> "$tmp_sql" <<SQL
\echo '🔹 Loading station events updates'
\copy cif_import.stage_station_events_update FROM '${EVENTS}' WITH (FORMAT csv, HEADER false);
SQL
fi

cat >> "$tmp_sql" <<SQL 
-- -------------------------------
-- Perform Schedule Deletions
-- -------------------------------

DELETE FROM schedules.schedules s
USING cif_import.stage_schedules_delete d
WHERE d.action = 'D'
  AND s.uid = d.uid
  AND s.stp_ind = d.stp_ind
  AND s.start_date = d.start_date;

-- ------------------------------------------------------------------------------------
-- Quick Upsert checks
-- If an "N" action record corresponds to an existing schedule, that should not happen!
-- N are applied by INSERT INTO path in the upsert query. 
-- If the schedule hits the UPDATE path, this is not desired but safely completed. It could
-- indicate a problem with updated not being applied properly
-- ------------------------------------------------------------------------------------

DO \$\$
DECLARE
  unexpected_count bigint;
BEGIN
  SELECT COUNT(*)
  INTO unexpected_count
  FROM cif_import.stage_schedules_update u
  JOIN schedules.schedules s
    ON s.uid = u.uid
   AND s.stp_ind = u.stp_ind
   AND s.start_date = u.start_date
  WHERE u.action = 'N';

  IF unexpected_count > 0 THEN
    RAISE NOTICE
      'Unexpected condition: % N schedules already exist and will be treated as updates.',
      unexpected_count;
  END IF;
END \$\$;

-- ------------------------------------------------------------------------------------
-- Quick Upsert checks
-- If an "R" action record does not correspond to an existing schedule, that should not happen!
-- R should normally applied by UPDATE. 
-- If it hits the INSERT INTO path of the upsert query below, this is not desired but safe, could be
-- indicative of a problem with previous updates not applied properly.
-- ------------------------------------------------------------------------------------

DO \$\$
DECLARE
  missing_count bigint;
BEGIN
  SELECT COUNT(*)
  INTO missing_count
  FROM cif_import.stage_schedules_update u
  LEFT JOIN schedules.schedules s
    ON s.uid = u.uid
   AND s.stp_ind = u.stp_ind
   AND s.start_date = u.start_date
  WHERE u.action = 'R'
  AND s.schedule_id IS NULL;

  IF missing_count > 0 THEN
    RAISE NOTICE
      'Unexpected condition: % R schedules refer to schedules that do not exist.',
      missing_count;
  END IF;
END \$\$;

-- -------------------------------
-- Perform Upserts
-- -------------------------------

-- We try to insert the schedule, but if there is one already matching the (uid, stp_ind, start_date)
-- then an update will happen instead.

-- If a schedule with action R takes the INSERT PATH, this indicates that there was nothing to update in the first place
-- It is handled safely here but is undesired behaviour.

-- See previous DO blocks for anomaly checks.
INSERT INTO schedules.schedules (
  uid, wttid, stp_ind, start_date, end_date, days_run, toc,
  origin, destination, start_time, end_time, schedule_json, action
)
SELECT
  uid, wttid, stp_ind, start_date, end_date, days_run, toc,
  origin, destination, start_time, end_time, schedule_json, action
FROM cif_import.stage_schedules_update
WHERE action IN ('N','R')
-- The ON CONFLICT should be the 'R' action path. On occasion, a 'N' schedule might get this far which could be indicative of
-- an issue with previous update not being applied properly.
-- However, if we can not insert due to an existing schedule, we need to update the schedule instead.
-- EXCLUDED is the the row which could not be inserted as one with the unique key of (uid, stp_ind, start_date) exists
ON CONFLICT (uid, stp_ind, start_date)
DO UPDATE SET
  wttid         = EXCLUDED.wttid,
  end_date      = EXCLUDED.end_date,
  days_run      = EXCLUDED.days_run,
  toc           = EXCLUDED.toc,
  origin        = EXCLUDED.origin,
  destination   = EXCLUDED.destination,
  start_time    = EXCLUDED.start_time,
  end_time      = EXCLUDED.end_time,
  schedule_json = EXCLUDED.schedule_json,
  action        = EXCLUDED.action;

-- ------------------------------------------------------------------------------------
-- Checking that there all station_events have a schedule_id - that is match a schedule
-- ------------------------------------------------------------------------------------
DO \$\$
DECLARE orphan_count bigint;
BEGIN
  SELECT COUNT(*)
  INTO orphan_count
  FROM cif_import.stage_station_events_update e
  LEFT JOIN schedules.schedules s
    ON s.uid = e.uid
   AND s.stp_ind = e.stp_ind
   AND s.start_date = e.start_date
  WHERE s.schedule_id IS NULL;

  IF orphan_count > 0 THEN
    RAISE NOTICE 'Warning: % staged events do not match any schedule (will not be inserted).', orphan_count;
  END IF;
END \$\$;

-- --------------------------------------------------
-- Delete station events for R and N action schedules
-- These will be replaced by events in stage_schedule_updates
-- --------------------------------------------------
\echo '🔹 Replacing station events for updated schedules (N/R)'

DELETE FROM schedules.station_events se
USING schedules.schedules s
JOIN cif_import.stage_schedules_update u
  ON u.action IN ('N','R')
 AND u.uid = s.uid
 AND u.stp_ind = s.stp_ind
 AND u.start_date = s.start_date
WHERE se.schedule_id = s.schedule_id;

-- ----------------------------------------------------------------------------------------------
-- Populate production events. 
-- When schedules are deleted - these are cascaded to station_events on via the FK on schedule_id
-- -----------------------------------------------------------------------------------------------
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
FROM cif_import.stage_station_events_update e
JOIN cif_import.stage_schedules_update u
  ON u.action IN ('N','R')
 AND u.uid = e.uid
 AND u.stp_ind = e.stp_ind
 AND u.start_date = e.start_date
JOIN schedules.schedules s
  ON s.uid = e.uid
 AND s.stp_ind = e.stp_ind
 AND s.start_date = e.start_date;

\echo '=============================='
\echo '🎉 Schedule SQL stage complete'
\echo '=============================='
SQL

[[ "${DEBUG:-}" == "1" ]] && echo "Generated SQL: $tmp_sql" >&2
cat "$tmp_sql"

