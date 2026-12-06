\echo '🔹 Creating app.unit_import_create_audit()'
CREATE OR REPLACE FUNCTION app.unit_import_create_audit_row(
    p_filename text,
    p_file_hash text,
    p_toc char(2),
    p_ltp_or_stp char(1),
    p_start_date date,
    p_end_date date,
    p_imported_by varchar(100),
    p_report_json jsonb
)
RETURNS bigint
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
DECLARE
    v_audit_id bigint;
BEGIN
    INSERT INTO unit_import.audit (
        filename,
        file_hash,
        toc,
        ltp_or_stp,
        start_date,
        end_date,
        imported_by,
        report_json
    )
    VALUES (
        p_filename,
        p_file_hash,
        p_toc,
        p_ltp_or_stp,
        p_start_date,
        p_end_date,
        p_imported_by,
        p_report_json
    )
    RETURNING audit_id
    INTO v_audit_id;

    RETURN v_audit_id;
END;
$function$;

\echo 'Creating app.unit_import_fetch_audit_by_id(...)'

CREATE OR REPLACE FUNCTION app.unit_import_fetch_audit_by_id(
    p_audit_id bigint
)
RETURNS TABLE (
    audit_id bigint,
    filename text,
    file_hash text,
    toc char(2),
    ltp_or_stp char(1),
    start_date date,
    end_date date,
    status text,
    imported_by varchar(100),
    imported_at timestamptz,
    report_json jsonb
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT
        a.audit_id,
        a.filename,
        a.file_hash,
        a.toc,
        a.ltp_or_stp,
        a.start_date,
        a.end_date,
        a.status::text,
        a.imported_by,
        a.imported_at,
        a.report_json
    FROM unit_import.audit a
    WHERE a.audit_id = p_audit_id;
$function$;

\echo 'app.unit_diagram_resolve_location_candidates(...)'

/*
    Resolves tiplocs againt:

    Date
    Operator
    Time
    Event Type (Arrival or departure)
    Wttid
    TOC - This reduces the number of location candidates (otherwise we would match 2T04 all over the country as wttids are reused all over the place!)
*/

CREATE OR REPLACE FUNCTION app.unit_diagram_resolve_location_candidates(
    p_probes_json json,
    p_date date,
    p_toc char(2),
    p_tolerance_seconds int
)
RETURNS TABLE (
    probe_id uuid,
    schedule_id bigint,
    location_alias text,
    alias_normalized text,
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
probes(probe_id, wttid, location_alias, alias_normalized, event_type, probe_time, probe_day_offset) AS (
    SELECT *
    FROM json_to_recordset(p_probes_json)
    AS p(
        probe_id uuid,
        wttid char(4),
        location_alias text,
        alias_normalized text,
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
    p.location_alias,
    p.alias_normalized,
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

/*
    Resolves schedule against:

     Resolves tiplocs againt:

        Date
        Time
        Event Type (Arrival or departure)
        Wttid
        Tiploc - No toc this time, as some operators use other operators schedules (e.g. GWR uses TfW move to Canton, and performs work for Heathrow Express)
*/

\echo 'app.unit_diagram_resolve_schedule_candidates(...)'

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


CREATE OR REPLACE FUNCTION app.unit_import_create_diagram_set(
    p_name TEXT,
    p_description TEXT,
    p_toc CHAR(2),
    p_created_by VARCHAR(100)
)
RETURNS BIGINT
LANGUAGE sql
AS $$
    INSERT INTO unit_import.diagram_sets (
        name,
        description,
        toc,
        created_by
    )
    VALUES (
        p_name,
        p_description,
        p_toc,
        p_created_by
    )
    RETURNING set_id;
$$;


CREATE OR REPLACE FUNCTION app.unit_import_insert_diagram_events(
    p_unit_diagram_id BIGINT,
    p_events JSONB
)
RETURNS INTEGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
DECLARE
    v_inserted INTEGER;
BEGIN
    IF jsonb_typeof(p_events) IS DISTINCT FROM 'array' THEN
        RAISE EXCEPTION 'Events must be a JSON array';
    END IF;

    INSERT INTO unit_import.unit_diagram_events (
        unit_diagram_id,
        event_no,
        segment_no,
        alias,
        alias_normalized,
        noteline,
        activity,
        route,
        event_times,
        day_offset,
        leg_mileage,
        wttid,
        coupled,
        resolved_tiploc,
        resolved_schedule_id,
        resolved_schedule_leg_no
    )
    SELECT
        p_unit_diagram_id,
        e.event_no,
        e.segment_no,
        e.alias,
        e.alias_normalized,
        e.noteline,
        e.activity,
        e.route,
        e.event_times,
        COALESCE(e.day_offset, 0),
        e.leg_mileage,
        e.wttid,
        e.coupled,
        NULLIF(TRIM(e.resolved_tiploc), ''),
        e.resolved_schedule_id,
        e.resolved_schedule_leg_no
    FROM jsonb_to_recordset(p_events) AS e(
        event_no INTEGER,
        segment_no INTEGER,
        alias VARCHAR(100),
        alias_normalized VARCHAR(100),
        noteline TEXT,
        activity VARCHAR(20),
        route VARCHAR(20),
        event_times TIME[],
        day_offset INTEGER,
        leg_mileage REAL,
        wttid VARCHAR(10),
        coupled TEXT,
        resolved_tiploc VARCHAR(7),
        resolved_schedule_id BIGINT,
        resolved_schedule_leg_no INT
    );

    GET DIAGNOSTICS v_inserted = ROW_COUNT;

    RETURN v_inserted;
END;
$$;


CREATE OR REPLACE FUNCTION app.unit_import_insert_diagram(
    p_set_id BIGINT,
    p_source_diagram_id BIGINT,
    p_depot CHAR(2),
    p_diag_number INTEGER,
    p_plan_type schedules.stp_type,
    p_start_date DATE,
    p_end_date DATE,
    p_daysrun SMALLINT,
    p_sod_fuel REAL,
    p_stock VARCHAR(5),
    p_toc CHAR(2)
)
RETURNS BIGINT
LANGUAGE sql
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    INSERT INTO unit_import.unit_diagrams (
        set_id,
        source_diagram_id,
        depot,
        diag_number,
        plan_type,
        start_date,
        end_date,
        daysrun,
        sod_fuel,
        stock,
        toc
    )
    VALUES (
        p_set_id,
        p_source_diagram_id,
        p_depot,
        p_diag_number,
        p_plan_type,
        p_start_date,
        p_end_date,
        p_daysrun,
        p_sod_fuel,
        p_stock,
        p_toc
    )
    RETURNING unit_diagram_id;
$$;

