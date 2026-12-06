\echo '🔹 Creating app.cif_import_fetch_reports()'

CREATE OR REPLACE FUNCTION app.cif_import_fetch_reports()
 RETURNS TABLE(audit_id bigint, 
filename text, 
update_ind char(1), 
extract_date date, 
extract_time time, 
imported_at timestamp, 
status TEXT, 
station_events integer, 
new_locations integer, 
amended_locations integer, 
deleted_locations integer)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO pg_catalog, pg_temp
AS $function$
SELECT
	ia.audit_id,
	ia.filename,
	ia.update_ind,
	ia.extract_date,
	ia.extract_time,
	ia.imported_at,
	ia.status::text AS status,
	ia.station_events,
	ia.new_locations,
	ia.amended_locations,
	ia.deleted_locations
	from cif_import.import_audit ia
	order by extract_date desc, extract_time desc, imported_at desc;
$function$;

\echo '🔹 Creating app.cif_import_fetch_report_by_id()'
CREATE OR REPLACE FUNCTION app.cif_import_fetch_report_by_id(p_id bigint)
 RETURNS TABLE(
 audit_id BIGINT,
                filename TEXT,
                file_hash TEXT,
                update_ind CHAR(1),
                extract_date DATE,
                extract_time TIME,
                last_file_reference TEXT,
                current_file_reference TEXT,
                imported_at TIMESTAMP,
                status TEXT,
                station_events BIGINT,
                new_locations BIGINT,
                amended_locations BIGINT,
                deleted_locations BIGINT,
                report_json JSONB)
 LANGUAGE sql
 STABLE
 STRICT 
 SECURITY DEFINER
 SET search_path TO pg_catalog, pg_temp
AS $function$
SELECT
	audit_id,
    ia.filename,
    ia.file_hash,
    ia.update_ind,
    ia.extract_date,
    ia.extract_time,
    ia.last_file_reference,
    ia.current_file_reference,
    ia.imported_at,
    ia.status::text AS status,
    ia.station_events,
    ia.new_locations,
    ia.amended_locations,
    ia.deleted_locations,
    ia.report_json
	FROM cif_import.import_audit ia
    WHERE ia.audit_id = p_id
    ORDER BY extract_date desc, extract_time desc, imported_at desc;
$function$;

\echo '🔹 Creating app.cif_import_fetch_health_status()'
CREATE OR REPLACE FUNCTION app.cif_import_fetch_health_status()
 RETURNS TABLE(
	audit_id BIGINT,
    filename TEXT,
	imported_at TIMESTAMP,
    extract_date DATE,
    extract_time TIME,
    age_seconds BIGINT,
    freshness TEXT
 )
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO pg_catalog, pg_temp
AS $function$
SELECT
latest.audit_id,
latest.filename,
latest.imported_at,
latest.extract_date,
latest.extract_time,
EXTRACT(EPOCH FROM (now() - latest.imported_at))::bigint AS age_seconds,
	CASE
        WHEN latest.imported_at IS NULL THEN 'OVERDUE'
        WHEN now() - latest.imported_at < interval '24 hours' THEN 'FRESH'
        WHEN now() - latest.imported_at < interval '36 hours' THEN 'AGING'
        ELSE 'OVERDUE'
    END AS freshness
    FROM (SELECT 1) AS dummy
    LEFT JOIN (
        SELECT ia.audit_id, ia.filename, ia.imported_at, ia.extract_date, ia.extract_time
        FROM cif_import.import_audit ia
        ORDER BY imported_at DESC
        LIMIT 1
) AS latest ON true;
$function$;

CREATE OR REPLACE FUNCTION app.cif_import_hash_exists(p_hash text)
RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT EXISTS (
        SELECT 1 FROM cif_import.import_audit a WHERE a.file_hash = p_hash
    );
$$;

CREATE OR REPLACE FUNCTION app.cif_import_insert_audit(
    p_filename text, p_file_hash text, p_update_ind text,
    p_imported_at timestamptz,
    p_station_events bigint, p_new_locations bigint,
    p_amended_locations bigint, p_deleted_locations bigint,
    p_last_file_reference text, p_current_file_reference text,
    p_extract_date date, p_extract_time time,
    p_report_json jsonb, p_ignore_duplicate boolean
)
RETURNS integer
LANGUAGE plpgsql VOLATILE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
DECLARE
    v_rows integer;
BEGIN
    INSERT INTO cif_import.import_audit (
        filename, file_hash, update_ind, imported_at,
        station_events, new_locations, amended_locations, deleted_locations,
        last_file_reference, current_file_reference, extract_date, extract_time,
        status, report_json
    ) VALUES (
        p_filename, p_file_hash, p_update_ind, COALESCE(p_imported_at, now()),
        p_station_events, p_new_locations, p_amended_locations, p_deleted_locations,
        p_last_file_reference, p_current_file_reference, p_extract_date, p_extract_time,
        'PARSED'::cif_import.update_file_status, p_report_json
    ) ON CONFLICT (file_hash) DO UPDATE
SET
    filename = EXCLUDED.filename,
    update_ind = EXCLUDED.update_ind,
    imported_at = EXCLUDED.imported_at,
    station_events = EXCLUDED.station_events,
    new_locations = EXCLUDED.new_locations,
    amended_locations = EXCLUDED.amended_locations,
    deleted_locations = EXCLUDED.deleted_locations,
    last_file_reference = EXCLUDED.last_file_reference,
    current_file_reference = EXCLUDED.current_file_reference,
    extract_date = EXCLUDED.extract_date,
    extract_time = EXCLUDED.extract_time,
    report_json = EXCLUDED.report_json,
    status = 'PARSED',
    failure_stage = NULL,
    failure_message = NULL,
    failed_at = NULL
WHERE cif_import.import_audit.status = 'FAILED'
  AND cif_import.import_audit.failure_stage = 'PARSING';

    GET DIAGNOSTICS v_rows = ROW_COUNT;
    IF v_rows = 0 AND p_ignore_duplicate IS NOT TRUE THEN
        RAISE EXCEPTION 'Duplicate import attempt for file: %', p_filename
            USING ERRCODE = '23505';
    END IF;
    RETURN v_rows;
END;
$$;

CREATE OR REPLACE FUNCTION app.cif_import_recent_imports(p_limit integer)
RETURNS TABLE (
    audit_id bigint, filename text, file_hash text, imported_at timestamptz,
    station_events integer, new_locations integer, amended_locations integer,
    deleted_locations integer, report_json text
)
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT a.audit_id::bigint, a.filename::text, a.file_hash::text,
           a.imported_at::timestamptz, a.station_events::integer,
           a.new_locations::integer, a.amended_locations::integer,
           a.deleted_locations::integer, a.report_json::text
    FROM cif_import.import_audit a
    ORDER BY a.imported_at DESC
    LIMIT p_limit;
$$;

CREATE OR REPLACE FUNCTION app.cif_clean()
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
BEGIN

    IF current_database() <> 'dt_dev' THEN
        RAISE EXCEPTION
            'CIF CLEAN is not permitted on database %',
            current_database();
    END IF;

    TRUNCATE TABLE

        -- Unit diagram data
        unit_import.audit,
        unit_import.diagram_set_links,
        unit_import.unit_diagram_events,
        unit_import.unit_diagrams,
        unit_import.diagram_sets,

        -- Schedule data
        schedules.station_events,
        schedules.schedules,
        schedules.timetables,

        -- Location data
        locations.diagram_alias_mapping,
        locations.tiplocs_versions,
        locations.tiplocs_master,
        locations.locations,

        -- CIF import and staging data
        cif_import.import_audit,
        cif_import.stage_locations_update,
        cif_import.stage_schedules_delete,
        cif_import.stage_schedules_update,
        cif_import.stage_station_events_update,
        cif_import.station_events_tmp

    RESTART IDENTITY RESTRICT;

END;
$$;

CREATE OR REPLACE FUNCTION app.cif_import_record_parse_failure(
    p_filename text,
    p_file_hash text,
    p_failure_message text
)
RETURNS void
LANGUAGE plpgsql
VOLATILE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
BEGIN
    INSERT INTO cif_import.import_audit AS a (
        filename,
        file_hash,
        status,
        failure_stage,
        failure_message,
        failed_at
    )
    VALUES (
        p_filename,
        p_file_hash,
        'FAILED',
        'PARSING',
        p_failure_message,
        now()
    )
    ON CONFLICT (file_hash) DO UPDATE
    SET
        status = 'FAILED',
        failure_stage = 'PARSING',
        failure_message = EXCLUDED.failure_message,
        failed_at = now()
    WHERE a.status = 'FAILED'
      AND a.failure_stage = 'PARSING';
END;
$$;

CREATE OR REPLACE FUNCTION app.cif_import_requires_parsing(
    p_hash text
)
RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT NOT EXISTS (
        SELECT 1
        FROM cif_import.import_audit a
        WHERE a.file_hash = p_hash
    )
    OR EXISTS (
        SELECT 1
        FROM cif_import.import_audit a
        WHERE a.file_hash = p_hash
          AND a.status = 'FAILED'
          AND a.failure_stage = 'PARSING'
    );
$$;

CREATE OR REPLACE FUNCTION app.cif_import_last_applied_date()
RETURNS DATE
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT MAX(extract_date)
    FROM cif_import.import_audit
    WHERE status = 'APPLIED'
      AND update_ind IN ('F', 'U')
      AND extract_date >= (
          SELECT MAX(extract_date)
          FROM cif_import.import_audit
          WHERE status = 'APPLIED'
            AND update_ind = 'F'
      );
$$;

CREATE OR REPLACE FUNCTION app.cif_import_last_parsed_date()
RETURNS DATE
LANGUAGE sql STABLE SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT MAX(extract_date)
    FROM cif_import.import_audit
    WHERE status = 'PARSED'
      AND update_ind IN ('F', 'U')
      AND extract_date >= (
          SELECT MAX(extract_date)
          FROM cif_import.import_audit
          WHERE status = 'PARSED'
            AND update_ind = 'F'
      );
$$;

CREATE OR REPLACE FUNCTION app.cif_import_last_full_date()
RETURNS DATE
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT MAX(extract_date)
    FROM cif_import.import_audit
    WHERE update_ind = 'F'
      AND status IN ('PARSED', 'APPLIED');
$$;
