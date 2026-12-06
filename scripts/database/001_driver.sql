\set ON_ERROR_STOP on

\echo '========================================'
\echo '🔹 Starting database bootstrap build'
\echo '========================================'

\echo 'Loading into : '
\conninfo

\echo '→ Running 002_bootstrap.sql'
\ir 002_bootstrap.sql

SET ROLE :"owner_role";
SET search_path TO pg_catalog, public;

\echo '→ Running 010_locations_schema.sql'
\ir 010_locations_schema.sql

\echo '→ Running 011_schedules_schema.sql'
\ir 011_schedules_schema.sql

\echo '→ Running 012_cif_import_schema.sql'
\ir 012_cif_import_schema.sql

\echo '→ Running 013_auth_schema.sql'
\ir 013_auth_schema.sql

\echo '→ Running 014_unit_import_schema.sql'
\ir 014_unit_import_schema.sql

\echo '→ Running 091_app_auth_fns.sql'
\ir 091_app_auth_fns.sql

\echo '→ Running 092_app_schedule_fns.sql'
\ir 092_app_schedule_fns.sql

\echo '→ Running 093_app_location_import_fns.sql'
\ir 093_app_location_import_fns.sql

\echo '→ Running 094_app_cif_import_fns.sql'
\ir 094_app_cif_import_fns.sql

\echo '→ Running 099_cif_importer_grants.sql'
\ir 099_cif_importer_grants.sql


RESET ROLE;

\echo '========================================'
\echo '✅ Database bootstrap build complete'
\echo '========================================'
