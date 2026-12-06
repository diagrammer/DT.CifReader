-- ==================================================
-- Function security
-- ==================================================

-- 1. Ensure correct ownership
ALTER FUNCTION app.user_preference_get(character varying,character varying)
    OWNER TO app_owner;

-- 2. Execute using the owner's privileges
ALTER FUNCTION app.user_preference_get(character varying,character varying)
    SECURITY DEFINER;

-- 3. Restrict the search path
ALTER FUNCTION app.user_preference_get(character varying,character varying)
    SET search_path = pg_catalog, pg_temp;

-- 4. Remove public execution
REVOKE ALL ON FUNCTION app.user_preference_get(character varying,character varying)
    FROM PUBLIC;

-- 5. Allow the application to execute it
GRANT EXECUTE ON FUNCTION app.user_preference_get(character varying,character varying)
    TO app_runtime;

-- 6. Just in case SECURITY DEFINER is missing!
ALTER FUNCTION app.schedules_active_schedules_for_date(date)
    SECURITY DEFINER;
