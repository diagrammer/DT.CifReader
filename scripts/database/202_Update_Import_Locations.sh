#!/usr/bin/env bash
set -euo pipefail

CIF_UPDATE_DIR="${1:?Usage: $0 /path/to/UPDATES}"


LOC="$CIF_UPDATE_DIR"/loc.csv
HD="$CIF_UPDATE_DIR"/hd.csv

for f in "$LOC" "$HD"; do
  [[ -f "$f" ]] || { echo "Missing file: $f" >&2; exit 1; }
done

tmp_sql="$(mktemp)"
trap 'rm -f "$tmp_sql"' EXIT

RAW_DATE=$(sed -n '2p' "$HD" | cut -d',' -f3)
EXTRACT_DATE="20${RAW_DATE:4:2}-${RAW_DATE:2:2}-${RAW_DATE:0:2}"

cat > "$tmp_sql" <<SQL  
\\echo '=============================='
\\echo '📦 Starting DB Update Process'
\\echo '=============================='

\\set ON_ERROR_STOP on

\\echo '🔹 Clearing existing data'

TRUNCATE cif_import.stage_locations_update RESTART IDENTITY;

-- -------------------------------
-- CSV loads
-- -------------------------------
SQL

if [[ -s "$LOC" ]]; then
  cat >> "$tmp_sql" <<SQL
\\echo '🔹 Loading location updates'
\\copy cif_import.stage_locations_update FROM '${LOC}' WITH (FORMAT csv, HEADER false);
SQL
fi

cat >> "$tmp_sql" <<SQL 

DO \$\$
    DECLARE
        extract_date date := '${EXTRACT_DATE}'::date;
        ta_new_tiploc_count bigint;        
        ta_duplicate_count bigint;
        ta_multiple_open_match_count bigint;
        ta_tiploc_not_found_count bigint;
        ta_tiploc_not_found varchar(7);
        ta_bad_date_count bigint;
        rec record;
        ti_duplicate_count bigint;
        ti_unexpected_insert_tiploc_count bigint;
        ti_unexpected_insert_tiploc varchar(7);
        td_duplicate_count bigint;
        td_multiple_open_match_count bigint;
        td_tiploc_not_found_count bigint;
        td_tiploc_not_found varchar(7);
    BEGIN
-- --------------------------------------------------------------------------------------------------
-- Update the tiplocs.master table
-- --------------------------------------------------------------------------------------------------
    INSERT INTO locations.tiplocs_master (tiploc)
    SELECT DISTINCT u.tiploc
    FROM cif_import.stage_locations_update u
    WHERE u.tiploc IS NOT NULL
    AND NOT EXISTS (
        SELECT 1
        FROM locations.tiplocs_master m
        WHERE m.tiploc = u.tiploc
    );

-- --------------------------------------------------------------------------------------------------
-- Test for TA functionality not scripted yet
-- --------------------------------------------------------------------------------------------------
    FOR rec IN (
        SELECT
            u.tiploc,
            u.new_tiploc
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TA' 
        AND NULLIF(BTRIM(u.new_tiploc), '') IS NOT NULL
    )
    LOOP
        RAISE NOTICE
            'Unsupported new_tiploc encountered: current TIPLOC %, replacement TIPLOC %, extract_date %',
            rec.tiploc, rec.new_tiploc, extract_date;
    END LOOP;

    SELECT COUNT(*)
    INTO ta_new_tiploc_count
    FROM cif_import.stage_locations_update u
    WHERE NULLIF(BTRIM(u.new_tiploc), '') IS NOT NULL;

    IF ta_new_tiploc_count > 0 THEN
        RAISE EXCEPTION
            'Location update aborted: % row(s) contain new_tiploc, which is not yet supported',
            ta_new_tiploc_count;
    END IF;


-- --------------------------------------------------------------------------------------------------
-- TD records - First check - make sure there are no duplicate TD records in the staging table
-- --------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO td_duplicate_count
    FROM (
        SELECT u.tiploc
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TD'
        GROUP BY u.tiploc
        HAVING COUNT(*) > 1
    ) d;

    IF td_duplicate_count > 0 THEN
        RAISE NOTICE
            'Unexpected condition: % TIPLOC(s) have duplicate TD rows in staging.',
            td_duplicate_count;

        FOR rec IN
            SELECT u.tiploc, COUNT(*) AS cnt
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TD'
            GROUP BY u.tiploc
            HAVING COUNT(*) > 1
        LOOP
            RAISE NOTICE
                'Unexpected condition: TIPLOC % appears % times as TD in staging.',
                rec.tiploc,
                rec.cnt;
        END LOOP;
        RAISE EXCEPTION
            'Unexpected condition: duplicate TD rows detected in staging. See previous notices for details.';
    END IF;

-- -----------------------------------------------------------------------------------------------------------------------
-- TD records - Second check - make sure that each TD matches does not match more than one row locations.tiplocs_versions. 
-- Exception thrown otherwise!
-- -----------------------------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO td_multiple_open_match_count
    FROM (
        SELECT u.tiploc
        FROM cif_import.stage_locations_update u
        JOIN locations.tiplocs_versions l
          ON l.tiploc = u.tiploc
        WHERE u.record_id = 'TD'
          AND l.valid_to IS NULL
        GROUP BY u.tiploc
        HAVING COUNT(*) > 1
    ) d;

    IF td_multiple_open_match_count > 0 THEN
        FOR rec IN
            SELECT u.tiploc, COUNT(*) AS cnt
            FROM cif_import.stage_locations_update u
            JOIN locations.tiplocs_versions l
              ON l.tiploc = u.tiploc
            WHERE u.record_id = 'TD'
              AND l.valid_to IS NULL
            GROUP BY u.tiploc
            HAVING COUNT(*) > 1
        LOOP
            RAISE NOTICE
                'Unexpected condition: TIPLOC % matched % open version rows for deletion.',
                rec.tiploc,
                rec.cnt;
        END LOOP;

        RAISE EXCEPTION
            'Unexpected condition: some TD TIPLOCs matched more than one open version row. See previous notices for details.';
    END IF;

-- ----------------------------------------------------------------------------------------------------------------------
-- Apply TD records - Third check before committing: these close off open end-dated rows 
-- from $EXTRACT_DATE. rather than perform a full deletion. If we can not find anything to 'delete', exception thrown!
-- ----------------------------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO td_tiploc_not_found_count
    FROM cif_import.stage_locations_update u
    WHERE u.record_id = 'TD'
    AND NOT EXISTS (
      SELECT 1
      FROM locations.tiplocs_versions l
      WHERE l.tiploc = u.tiploc
        AND l.valid_to IS NULL
    );

    IF td_tiploc_not_found_count > 0 THEN
        FOR td_tiploc_not_found IN 
            SELECT DISTINCT u.tiploc
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TD'
            AND NOT EXISTS (
                SELECT 1
                FROM locations.tiplocs_versions l
                WHERE l.tiploc = u.tiploc
                AND l.valid_to IS NULL
            )
        LOOP
            RAISE NOTICE
            'Unexpected condition: TIPLOC % could not be matched to an already-open version row for deletion.',
            td_tiploc_not_found;
        END LOOP;
        RAISE EXCEPTION
              'Unexpected condition: there are % unexpected TIPLOCs which could not be matched for deletion. See previous notices for details.',
              td_tiploc_not_found_count;
    ELSE
        UPDATE locations.tiplocs_versions l
        SET valid_to = extract_date - 1
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TD'
        AND l.tiploc = u.tiploc
        AND l.valid_to IS NULL;
    END IF;

-- ----------------------------------------------------------------------------------------
-- TA records - First check - make sure there are no duplicate TIPLOCs in the staging table
-- ----------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO ta_duplicate_count
    FROM (
        SELECT u.tiploc
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TA'
        GROUP BY u.tiploc
        HAVING COUNT(*) > 1
    ) d;

    IF ta_duplicate_count > 0 THEN
        RAISE NOTICE
            'Unexpected condition: % TIPLOC(s) have duplicate TA rows in staging.',
            ta_duplicate_count;

        FOR rec IN
            SELECT u.tiploc, COUNT(*) AS cnt
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TA'
            GROUP BY u.tiploc
            HAVING COUNT(*) > 1
        LOOP
            RAISE NOTICE
                'Unexpected condition: TIPLOC % appears % times as TA in staging.',
                rec.tiploc,
                rec.cnt;
        END LOOP;

        RAISE EXCEPTION
            'Unexpected condition: duplicate TA rows detected in staging. See previous notices for details.';
    END IF;

-- -----------------------------------------------------------------------------------------------------------------------
-- TA records - Second check - make sure that each TA matches does not match more than one row locations.tiplocs_versions. 
-- Exception thrown otherwise!
-- -----------------------------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO ta_multiple_open_match_count
    FROM (
        SELECT u.tiploc
        FROM cif_import.stage_locations_update u
        JOIN locations.tiplocs_versions l
          ON l.tiploc = u.tiploc
        WHERE u.record_id = 'TA'
          AND l.valid_to IS NULL
        GROUP BY u.tiploc
        HAVING COUNT(*) > 1
    ) d;

    IF ta_multiple_open_match_count > 0 THEN
        FOR rec IN
            SELECT u.tiploc, COUNT(*) AS cnt
            FROM cif_import.stage_locations_update u
            JOIN locations.tiplocs_versions l
              ON l.tiploc = u.tiploc
            WHERE u.record_id = 'TA'
              AND l.valid_to IS NULL
            GROUP BY u.tiploc
            HAVING COUNT(*) > 1
        LOOP
            RAISE NOTICE
                'Unexpected condition: TIPLOC % matched % open version rows for amendment.',
                rec.tiploc,
                rec.cnt;
        END LOOP;

        RAISE EXCEPTION
            'Unexpected condition: some TA TIPLOCs matched more than one open version row. See previous notices for details.';
    END IF;
-- ----------------------------------------------------------------------------------------------------------------------
-- TA records - Third check: ensure that the open row begins before the $EXTRACT_DATE
-- ----------------------------------------------------------------------------------------------------------------------
    FOR rec IN (
        SELECT u.tiploc, v.valid_from
        FROM cif_import.stage_locations_update u
        JOIN locations.tiplocs_versions v
          ON v.tiploc = u.tiploc
         AND v.valid_to IS NULL
        WHERE u.record_id = 'TA'
          AND v.valid_from >= extract_date
    )
    LOOP
        RAISE NOTICE
            'TA invalid for TIPLOC %: open row valid_from % is not earlier than extract_date %',
            rec.tiploc, rec.valid_from, extract_date;
    END LOOP;

    SELECT COUNT(*)
    INTO ta_bad_date_count
    FROM cif_import.stage_locations_update u
    JOIN locations.tiplocs_versions v
      ON v.tiploc = u.tiploc
     AND v.valid_to IS NULL
    WHERE u.record_id = 'TA'
      AND v.valid_from >= extract_date;

    IF ta_bad_date_count > 0 THEN
        RAISE EXCEPTION 'TA validation failed: one or more rows would violate temporal ordering';
    END IF;

-- ----------------------------------------------------------------------------------------------------------------------
-- Apply TA records - Fourth check before committing: these close off open end-dated rows and insert a new open-dated row
-- from $EXTRACT_DATE. If we can not find anything to amend, exception thrown!
-- ----------------------------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO ta_tiploc_not_found_count
    FROM cif_import.stage_locations_update u
    WHERE u.record_id = 'TA'
    AND NOT EXISTS (
      SELECT 1
      FROM locations.tiplocs_versions l
      WHERE l.tiploc = u.tiploc
        AND l.valid_to IS NULL
    );

    IF ta_tiploc_not_found_count > 0 THEN
        FOR ta_tiploc_not_found IN 
            SELECT DISTINCT u.tiploc
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TA'
            AND NOT EXISTS (
                SELECT 1
                FROM locations.tiplocs_versions l
                WHERE l.tiploc = u.tiploc
                AND l.valid_to IS NULL
            )
        LOOP
            RAISE NOTICE
            'Unexpected condition: % could not match an already-open TIPLOC.',
            ta_tiploc_not_found;
        END LOOP;
        RAISE EXCEPTION
              'Unexpected condition: there are % unexpected TIPLOCs which could not be matched for amendment. See previous notices for details.',
              ta_tiploc_not_found_count;
        ELSE
            UPDATE locations.tiplocs_versions l
            SET valid_to = extract_date - 1
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TA'
            AND l.tiploc = u.tiploc
            AND l.valid_to IS NULL;

            INSERT INTO locations.tiplocs_versions (tiploc, valid_from, valid_to, caps_id, nalco, tps_desc, nlc_check, stanox, pompcp, crs, capri_desc)
            SELECT u.tiploc, extract_date, NULL, u.caps_id, u.nalco, u.tps_desc, u.nlc_check, u.stanox, u.pompcp, u.crs, u.capri_desc 
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TA';
        END IF;

-- --------------------------------------------------------------------------------------------------
-- TI records - First check - make sure there are no duplicate TI records in the staging table
-- --------------------------------------------------------------------------------------------------
    SELECT COUNT(*)
    INTO ti_duplicate_count
    FROM (
        SELECT u.tiploc
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TI'
        GROUP BY u.tiploc
        HAVING COUNT(*) > 1
    ) d;

    IF ti_duplicate_count > 0 THEN
        RAISE NOTICE
            'Unexpected condition: % TIPLOC(s) have duplicate TI rows in staging.',
            ti_duplicate_count;

        FOR rec IN
            SELECT u.tiploc, COUNT(*) AS cnt
            FROM cif_import.stage_locations_update u
            WHERE u.record_id = 'TI'
            GROUP BY u.tiploc
            HAVING COUNT(*) > 1
        LOOP
            RAISE NOTICE
                'Unexpected condition: TIPLOC % appears % times as TI in staging.',
                rec.tiploc,
                rec.cnt;
        END LOOP;
        RAISE EXCEPTION
            'Unexpected condition: duplicate TI rows detected in staging. See previous notices for details.';
    END IF;

-- -------------------------------------------------------------------------------------------------------------
-- TI records - second check - make sure that the TIPLOC to be inserted does not already exist with an open date
-- otherwise add the location
-- -------------------------------------------------------------------------------------------------------------

    SELECT COUNT(*)
    INTO ti_unexpected_insert_tiploc_count
    FROM cif_import.stage_locations_update u
    JOIN locations.tiplocs_versions l
      ON u.tiploc = l.tiploc
    WHERE u.record_id = 'TI'
      AND l.valid_to IS NULL;

    IF ti_unexpected_insert_tiploc_count > 0 THEN
        RAISE NOTICE
          'Unexpected condition: % TI record(s) matched an already-open TIPLOC.',
          ti_unexpected_insert_tiploc_count;

        FOR ti_unexpected_insert_tiploc IN
            SELECT DISTINCT u.tiploc
            FROM cif_import.stage_locations_update u
            JOIN locations.tiplocs_versions l
              ON u.tiploc = l.tiploc
            WHERE u.record_id = 'TI'
              AND l.valid_to IS NULL
        LOOP
            RAISE NOTICE
              'Unexpected condition: location % shown to be inserted however already has an open version row in locations.tiplocs_versions.',
              ti_unexpected_insert_tiploc;
        END LOOP;
        RAISE EXCEPTION
              'Unexpected condition: there are % unexpected TIPLOCs to be inserted which already exist. See previous notices for details.',
              ti_unexpected_insert_tiploc_count;
            
    ELSE 
        INSERT INTO locations.tiplocs_versions (tiploc, valid_from, valid_to, caps_id, nalco, tps_desc, nlc_check, stanox, pompcp, crs, capri_desc)
        SELECT u.tiploc, extract_date, NULL, u.caps_id, u.nalco, u.tps_desc, u.nlc_check, u.stanox, u.pompcp, u.crs, u.capri_desc 
        FROM cif_import.stage_locations_update u
        WHERE u.record_id = 'TI';
    END IF;
    END \$\$;

\\echo '======================================='
\\echo '🎉 Location SQL stage complete'
\\echo '======================================='
SQL

[[ "${DEBUG:-}" == "1" ]] && echo "Generated SQL: $tmp_sql" >&2
cat "$tmp_sql"
