\echo '🔹 Creating app.locations_for_date()'
CREATE OR REPLACE FUNCTION app.locations_for_date(p_tiploc character varying, p_date date)
 RETURNS TABLE(tiploc character varying, crs character, stanox character varying, tps_desc character varying, valid_from date, valid_to date)
 LANGUAGE sql
 STABLE STRICT SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'pg_temp'
AS $function$
SELECT v.tiploc,
    v.crs,
    v.stanox,
    v.tps_desc,
	v.valid_from,
	v.valid_to
    FROM locations.tiplocs_versions v
    WHERE tiploc = p_tiploc
	AND p_date >= valid_from
	AND (valid_to IS NULL OR p_date < valid_to)
	ORDER BY tiploc
	LIMIT 1
$function$;

\echo '🔹 Creating function app.location_tiploc_from_alias'
CREATE OR REPLACE FUNCTION app.location_tiploc_from_alias(
    p_toc varchar(2),
    p_aliases text[]
)
RETURNS TABLE (
    alias_normalized text,
    preferred_tiploc varchar(7)
)
LANGUAGE sql
SECURITY DEFINER
SET search_path TO 'pg_catalog', 'pg_temp'
AS $function$
SELECT alias_normalized, tiploc FROM locations.diagram_alias_mapping WHERE alias_normalized = ANY(p_aliases) AND toc = p_toc ORDER BY alias_normalized
$function$;

\echo '🔹 Creating function app.location_insert_aliases'
CREATE OR REPLACE FUNCTION app.location_insert_aliases(
    p_toc varchar(2),
    p_aliases text[],
    p_tiplocs varchar(7)[]
)
RETURNS integer
LANGUAGE plpgsql
VOLATILE
SECURITY DEFINER
SET search_path TO 'pg_catalog', 'pg_temp'
AS $function$
DECLARE
    v_invalid_tiplocs text[];
    v_inserted integer;
BEGIN
    -- basic null checks and also making sure that number of arguments for aliases and tiplocs match
    IF btrim(p_toc) = ''
       OR EXISTS (
           SELECT 1
           FROM unnest(p_aliases) AS a(alias)
           WHERE btrim(a.alias) = ''
       )
       OR EXISTS (
           SELECT 1
           FROM unnest(p_tiplocs) AS t(tiploc)
           WHERE btrim(t.tiploc) = ''
       ) THEN
        RAISE EXCEPTION 'Blank TOC, alias or TIPLOC is not permitted';
   END IF;

    IF cardinality(p_aliases) <> cardinality(p_tiplocs) THEN
        RAISE EXCEPTION 'Alias and TIPLOC array lengths differ';
    END IF;

    IF array_position(p_aliases, NULL) IS NOT NULL
       OR array_position(p_tiplocs, NULL) IS NOT NULL THEN
        RAISE EXCEPTION 'Null elements are not permitted in alias or TIPLOC arrays';
    END IF;

    --ensure existence of supplied TIPLOCs
    SELECT array_agg(DISTINCT submitted.tiploc)
    INTO v_invalid_tiplocs
    FROM unnest(p_tiplocs) AS submitted(tiploc)
    WHERE NOT EXISTS (
        SELECT 1
        FROM locations.tiplocs_master AS master
        WHERE master.tiploc = submitted.tiploc
    );

    IF v_invalid_tiplocs IS NOT NULL THEN
        RAISE EXCEPTION
            'Unknown or null TIPLOCs: %',
            v_invalid_tiplocs;
    END IF;

    INSERT INTO locations.diagram_alias_mapping (
        toc,
        alias_normalized,
        tiploc
    )
    SELECT
        p_toc,
        a.alias,
        t.tiploc
    FROM unnest(p_aliases) WITH ORDINALITY AS a(alias, n)
    JOIN unnest(p_tiplocs) WITH ORDINALITY AS t(tiploc, n)
        USING (n);

    GET DIAGNOSTICS v_inserted = ROW_COUNT;

    RETURN v_inserted;
END;
$function$;

CREATE OR REPLACE FUNCTION app.locations_tiploc_exists(p_tiploc text)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM locations.tiplocs_master
        WHERE tiploc = upper(trim(p_tiploc))
    );
$$;

