\set ON_ERROR_STOP on

BEGIN;

-- =========================================================
-- 1. Roles
-- =========================================================


SELECT format(
    'CREATE ROLE %I %s
        NOSUPERUSER
        NOCREATEDB
        NOCREATEROLE
        NOINHERIT',
    r.role_name,
    r.login_mode
)
FROM (
    VALUES
        (:'owner_role',   'NOLOGIN'),
        (:'admin_role',   'LOGIN'),
        (:'runtime_role', 'LOGIN'),
        (:'importer',     'LOGIN')
) AS r(role_name, login_mode)
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_roles p
    WHERE p.rolname = r.role_name
)
\gexec

-- Allow :"admin_role" to become :"owner_role" explicitly with SET ROLE
GRANT :"owner_role" TO :"admin_role";
REVOKE ALL PRIVILEGES ON DATABASE :"DBNAME" FROM PUBLIC;

-- Optional but sensible: keep runtime search_path tight.
ALTER ROLE :"runtime_role" SET search_path = pg_catalog;

GRANT CONNECT, TEMPORARY ON DATABASE :"DBNAME" TO :"admin_role";
GRANT CONNECT ON DATABASE :"DBNAME" TO :"runtime_role";
GRANT CONNECT ON DATABASE :"DBNAME" TO :"importer";

-- =========================================================
-- 2. Schema ownership
--    Run these only for schemas that already exist.
-- =========================================================
CREATE SCHEMA IF NOT EXISTS app;
CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS schedules;
CREATE SCHEMA IF NOT EXISTS locations;
CREATE SCHEMA IF NOT EXISTS cif_import;
CREATE SCHEMA IF NOT EXISTS unit_import;

ALTER SCHEMA app OWNER TO :"owner_role";
ALTER SCHEMA auth OWNER TO :"owner_role";
ALTER SCHEMA schedules OWNER TO :"owner_role";
ALTER SCHEMA locations OWNER TO :"owner_role";
ALTER SCHEMA cif_import OWNER TO :"owner_role";
ALTER SCHEMA unit_import OWNER TO :"owner_role";

CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA public;

-- =========================================================
-- 3. Existing object ownership
--    These require the current executing user to own the objects
--    already, or be superuser.
-- =========================================================

-- Replace old_owner_name with the role that currently owns the objects
-- if needed, then run separately:
-- REASSIGN OWNED BY your_user_name TO :"owner_role";

-- =========================================================
-- 4. Schema access for runtime
-- =========================================================

GRANT USAGE ON SCHEMA app TO :"runtime_role";
GRANT USAGE ON SCHEMA public TO :"owner_role";

-- Deliberately do NOT grant USAGE on internal schemas to :"runtime_role"
-- unless you later find a genuine need.

-- =========================================================
-- 5. Existing app function privileges
-- =========================================================

REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA app FROM PUBLIC;

GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA app TO :"runtime_role";

-- =========================================================
-- 6. Default privileges for future app functions
-- =========================================================

ALTER DEFAULT PRIVILEGES FOR ROLE :"owner_role" IN SCHEMA app
GRANT EXECUTE ON FUNCTIONS TO :"runtime_role";

ALTER DEFAULT PRIVILEGES FOR ROLE :"owner_role"
REVOKE EXECUTE ON FUNCTIONS FROM PUBLIC;

REVOKE ALL ON SCHEMA public FROM PUBLIC;

COMMIT;

-- =========================================================
-- 7. Verification queries
-- =========================================================

-- Role existence
SELECT rolname, rolcanlogin, rolinherit
FROM pg_roles
WHERE rolname IN (:'owner_role', :'admin_role', :'runtime_role')
ORDER BY rolname;

-- Schema ownership
SELECT nspname AS schema_name,
       pg_get_userbyid(nspowner) AS owner
FROM pg_namespace
WHERE nspname IN ('app', 'auth', 'schedules', 'locations')
ORDER BY nspname;

-- Runtime schema access
SELECT 'app' AS schema_name,
       has_schema_privilege(:'runtime_role', 'app', 'USAGE') AS runtime_has_usage;

-- Existing app function execute privileges
SELECT n.nspname AS schema_name,
       p.proname AS function_name,
       pg_get_function_identity_arguments(p.oid) AS args,
       has_function_privilege(:'runtime_role', p.oid, 'EXECUTE') AS runtime_can_execute
FROM pg_proc p
JOIN pg_namespace n ON n.oid = p.pronamespace
WHERE n.nspname = 'app'
ORDER BY p.proname, pg_get_function_identity_arguments(p.oid);
