-- ============================================================
-- 095: Permissions for the CIF importer role
--
-- The bash scripts (101, 201, 202, 203) connect as the
-- importer role, not the runtime role. This gives it exactly what
-- those scripts use, and nothing more.
--
-- The role itself (and its password) is created elsewhere.
--
-- Usage (run as a superuser, or as the owner of the objects):
--   psql -d dt_dev -v importer=dt_dev_cif_importer -f 015_cif_importer_grants.sql
--
-- Must run after the tables (003-005) and app functions (094).
-- ============================================================

\set ON_ERROR_STOP on

\if :{?importer}
\else
  \echo 'Set the role first: psql -v importer=<role_name> -f 095_cif_importer_grants.sql'
  \quit
\endif

\echo '🔹 Granting CIF importer permissions to' :"importer"

-- ------------------------------------------------------------
-- Schema access
-- ------------------------------------------------------------
GRANT USAGE ON SCHEMA app, cif_import, locations, schedules
    TO :"importer";

-- ------------------------------------------------------------
-- The one app function the shell scripts call directly (201)
-- ------------------------------------------------------------
GRANT EXECUTE ON FUNCTION app.cif_import_last_applied_date()
    TO :"importer";

-- ------------------------------------------------------------
-- Staging tables: load, read, truncate
-- ------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE, DELETE, TRUNCATE ON
    cif_import.station_events_tmp,
    cif_import.stage_schedules_update,
    cif_import.stage_station_events_update,
    cif_import.stage_schedules_delete,
    cif_import.stage_locations_update
    TO :"importer";

-- ------------------------------------------------------------
-- Audit table: read, and move status along (PARSED -> APPLYING ...)
-- ------------------------------------------------------------
GRANT SELECT, UPDATE ON cif_import.import_audit
    TO :"importer";

-- ------------------------------------------------------------
-- Locations
-- (UPDATE is also what lets the FULL import take its table locks)
-- ------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE ON
    locations.locations,
    locations.tiplocs_master,
    locations.tiplocs_versions
    TO :"importer";

-- tiplocs_versions uses a serial id, so it needs its sequence
GRANT USAGE ON ALL SEQUENCES IN SCHEMA locations
    TO :"importer";

-- ------------------------------------------------------------
-- Schedules
-- ------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE, DELETE ON schedules.schedules
    TO :"importer";

GRANT SELECT, INSERT, DELETE ON schedules.station_events
    TO :"importer";

-- ------------------------------------------------------------
-- Quick check: every line should say true
-- ------------------------------------------------------------
SELECT
    has_schema_privilege(:'importer', 'app', 'USAGE')                              AS app_usage,
    has_function_privilege(:'importer',
        'app.cif_import_last_applied_date()', 'EXECUTE')                           AS can_run_last_applied,
    has_table_privilege(:'importer', 'cif_import.import_audit', 'UPDATE')          AS can_update_audit,
    has_table_privilege(:'importer', 'schedules.schedules', 'DELETE')              AS can_delete_schedules,
    has_table_privilege(:'importer', 'locations.tiplocs_versions', 'INSERT')       AS can_insert_versions;
