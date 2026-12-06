CREATE OR REPLACE FUNCTION app.unit_diagram_resolve_schedule_candidates_debug(
    p_location text,
    p_wttid char(4),
    p_time time,
    p_date date,
    p_day_offset int,
    p_toc char(2),
    p_tolerance_seconds int
)
RETURNS TABLE (
    probe_id uuid,
    schedule_id bigint,
    tiploc varchar(7),
    wttid char(4),
    probe_time time,
    event_type text,
    probe_day_offset int,
    leg_no int,
    hits int,
    best_delta_seconds int,
    rank int
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
WITH
probes (
    probe_id,
    wttid,
    tiploc,
    event_type,
    probe_time,
    probe_day_offset
) AS (
    SELECT
        gen_random_uuid(),
        p_wttid,
        p_location,
        'D'::text,
        p_time,
        p_day_offset
),
active_schedules AS (
    SELECT s.schedule_id, s.wttid
    FROM schedules.schedules s
    JOIN (SELECT DISTINCT p.wttid FROM probes p) pw
      ON pw.wttid = s.wttid
    WHERE s.stp_ind = 'P'::schedules.stp_type
      AND s.toc = p_toc
      AND p_date BETWEEN s.start_date AND s.end_date
      AND (s.days_run & (1 << (EXTRACT(ISODOW FROM p_date)::int - 1))) <> 0
),
matches AS (
    SELECT
        p.probe_id,
        a.schedule_id,
        e.location AS tiploc,
        e.leg_no,
        ABS(EXTRACT(EPOCH FROM (e.wtt_event - p.probe_time)))::int AS delta_seconds
    FROM probes p
    JOIN active_schedules a
      ON a.wttid = p.wttid
    JOIN schedules.station_events e
      ON e.schedule_id = a.schedule_id
     AND e.location = p.tiploc
     AND e.day_offset = p.probe_day_offset
     AND (
            (p.event_type = 'D' AND e.event_type IN ('D'::schedules.station_event, 'O'::schedules.station_event))
         OR (p.event_type = 'A' AND e.event_type IN ('A'::schedules.station_event, 'T'::schedules.station_event))
     )
    WHERE ABS(EXTRACT(EPOCH FROM (e.wtt_event - p.probe_time))) <= p_tolerance_seconds
),
aggregated AS (
    SELECT
        probe_id,
        schedule_id,
        tiploc,
        leg_no,
        COUNT(*)::int AS hits,
        MIN(delta_seconds)::int AS best_delta_seconds
    FROM matches
    GROUP BY probe_id, schedule_id, tiploc, leg_no
),
ranked AS (
    SELECT
        probe_id,
        schedule_id,
        tiploc,
        leg_no,
        hits,
        best_delta_seconds,
        ROW_NUMBER() OVER (
            PARTITION BY probe_id
            ORDER BY hits DESC,
                     best_delta_seconds ASC,
                     tiploc ASC,
                     leg_no ASC
        )::int AS rank
    FROM aggregated
)
SELECT
    r.probe_id,
    r.schedule_id,
    p.tiploc,
    r.tiploc,
    p.wttid,
    p.probe_time,
    p.event_type,
    p.probe_day_offset,
    r.leg_no,
    r.hits,
    r.best_delta_seconds,
    r.rank
FROM ranked r
JOIN probes p
  ON p.probe_id = r.probe_id
ORDER BY p.probe_day_offset, p.probe_time, r.rank;
$function$;
























CREATE OR REPLACE FUNCTION app.unit_diagram_resolve_schedule_candidates(
    p_probes_json json,
    p_date date,
    p_toc char(2),
    p_tolerance_seconds int
)
RETURNS TABLE (
    probe_id uuid,
    schedule_id bigint,
    probe_tiploc varchar(7),
    result_tiploc varchar(7),
    wttid char(4),
    probe_time time,
    event_type text,
    probe_day_offset int,
    leg_no int,
    hits int,
    best_delta_seconds int,
    rank int
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
WITH
probes(probe_id, wttid, tiploc, event_type, probe_time, probe_day_offset) AS (
    SELECT *
    FROM json_to_recordset(p_probes_json)
    AS p(
        probe_id uuid,
        wttid char(4),
        tiploc text,
        event_type text,
        probe_time time,
        probe_day_offset int
    )
),
active_schedules AS (
    SELECT s.schedule_id, s.wttid
    FROM schedules.schedules s
    JOIN (SELECT DISTINCT p.wttid FROM probes p) pw
      ON pw.wttid = s.wttid
    WHERE s.stp_ind = 'P'::schedules.stp_type
      AND p_date BETWEEN s.start_date AND s.end_date
      AND (s.days_run & (1 << (EXTRACT(ISODOW FROM p_date)::int - 1))) <> 0
),
matches AS (
    SELECT
        p.probe_id,
        a.schedule_id,
        e.location AS tiploc,
        e.leg_no,
        ABS(EXTRACT(EPOCH FROM (e.wtt_event - p.probe_time)))::int AS delta_seconds
    FROM probes p
    JOIN active_schedules a
      ON a.wttid = p.wttid
    JOIN schedules.station_events e
      ON e.schedule_id = a.schedule_id
     AND e.day_offset = p.probe_day_offset
     AND e.location = p.tiploc
     AND (
            (p.event_type = 'D' AND e.event_type IN ('D'::schedules.station_event, 'O'::schedules.station_event))
         OR (p.event_type = 'A' AND e.event_type IN ('A'::schedules.station_event, 'T'::schedules.station_event))
     )
    WHERE ABS(EXTRACT(EPOCH FROM (e.wtt_event - p.probe_time))) <= p_tolerance_seconds
),
aggregated AS (
    SELECT
        probe_id,
        schedule_id,
        tiploc,
        leg_no,
        COUNT(*)::int AS hits,
        MIN(delta_seconds)::int AS best_delta_seconds
    FROM matches
    GROUP BY probe_id, schedule_id, tiploc, leg_no
),
ranked AS (
    SELECT
        probe_id,
        schedule_id,
        tiploc,
        leg_no,
        hits,
        best_delta_seconds,
        ROW_NUMBER() OVER (
            PARTITION BY probe_id
            ORDER BY hits DESC,
                     best_delta_seconds ASC,
                     tiploc ASC,
                     leg_no ASC
        )::int AS rank
    FROM aggregated
)
SELECT
    r.probe_id,
    r.schedule_id,
    p.tiploc,
    r.tiploc,
    p.wttid,
    p.probe_time,
    p.event_type,
    p.probe_day_offset,
    r.leg_no,
    r.hits,
    r.best_delta_seconds,
    r.rank
FROM ranked r
JOIN probes p
  ON p.probe_id = r.probe_id
ORDER BY p.probe_day_offset, p.probe_time, r.rank;
$function$;
