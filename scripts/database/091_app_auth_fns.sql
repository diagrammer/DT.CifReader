\echo '==============================='
\echo '📦 Starting app schema DB setup'
\echo '==============================='

\set ON_ERROR_STOP on

BEGIN;
-- -------------------------------
-- Schema
-- -------------------------------
\echo '🔹 Creating user_login_lookup()'

CREATE OR REPLACE FUNCTION app.user_login_lookup(p_username text)
RETURNS TABLE (
    username text,
    password text,
    enabled boolean
)
LANGUAGE sql
STABLE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT
        u.username::text,
        u.password::text,
        u.enabled
    FROM auth.users u
    WHERE u.username = p_username;
$function$;

\echo '🔹 Creating user_authorities_for()'
CREATE OR REPLACE FUNCTION app.user_authorities_for(p_username text)
RETURNS TABLE (
    authority text
)
LANGUAGE sql
STABLE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT
        a.authority::text
    FROM auth.authorities a
    WHERE a.username = p_username
    ORDER BY a.authority;
$function$;

\echo '🔹 Creating users_get_with_roles()'
CREATE OR REPLACE FUNCTION app.users_get_with_roles()
RETURNS TABLE (
    username text,
    enabled boolean,
    authority text
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT
        u.username::text,
        u.enabled,
        a.authority::text
    FROM auth.users u
    LEFT JOIN auth.authorities a
        ON u.username = a.username
    ORDER BY u.username, a.authority;
$function$;

\echo '🔹 Creating user_exists()'
CREATE OR REPLACE FUNCTION app.user_exists(p_username text)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT EXISTS (
            SELECT 1 FROM auth.users WHERE username = p_username
        )
$function$;

\echo '🔹 Creating user_set_enabled()'
CREATE OR REPLACE FUNCTION app.user_set_enabled(p_username text, p_enabled boolean)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH updated AS (
        UPDATE auth.users
        SET enabled = p_enabled
        WHERE username = p_username
        AND enabled IS DISTINCT FROM p_enabled
        RETURNING 1
    )
    SELECT COUNT(*) FROM updated;
$function$;

\echo '🔹 Creating user_change_password()'
CREATE OR REPLACE FUNCTION app.user_change_password(p_username text, p_password_hash text)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH updated AS (
        UPDATE auth.users
        SET password = p_password_hash
        WHERE username = p_username
        RETURNING 1
    )
    SELECT COUNT(*) FROM updated;
$function$;

\echo '🔹 Creating user_create()'
CREATE OR REPLACE FUNCTION app.user_create(
    p_username text,
    p_password_hash text,
    p_enabled boolean
)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH inserted AS (
        INSERT INTO auth.users(username, password, enabled)
        VALUES (p_username, p_password_hash, p_enabled)
        RETURNING 1
    )
    SELECT COUNT(*) FROM inserted;
$function$;

\echo '🔹 Creating user_role_grant()'
CREATE OR REPLACE FUNCTION app.user_authority_grant(
    p_username text,
    p_authority text
)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH inserted AS (
        INSERT INTO auth.authorities(username, authority) 
        VALUES (p_username, p_authority)
        ON CONFLICT DO NOTHING
        RETURNING 1
    )
    SELECT COUNT(*) FROM inserted;
$function$;

\echo '🔹 Creating user_role_revoke()'
CREATE OR REPLACE FUNCTION app.user_authority_revoke(p_username text)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH deleted AS (
        DELETE FROM auth.users
        WHERE username = p_username
        RETURNING 1
    )
    SELECT COUNT(*) FROM deleted;
$function$;

\echo '🔹 Creating user_delete()'
CREATE OR REPLACE FUNCTION app.user_delete(p_username text)
RETURNS INTEGER
LANGUAGE sql
VOLATILE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    WITH deleted AS (
        DELETE FROM auth.users
        WHERE username = p_username
        RETURNING 1
    )
    SELECT COUNT(*) FROM deleted;
$function$;
COMMIT;

\echo '🔹 Creating user_preference_get()'
CREATE OR REPLACE FUNCTION app.user_preference_get(
    p_username varchar,
    p_key varchar
)
RETURNS jsonb
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = 'pg_catalog,pg_temp'
AS $$
    SELECT preference_value
    FROM auth.user_preferences
    WHERE username = p_username
      AND preference_key = p_key;
$$;

\echo '🔹 Creating user_preference_upsert()'
CREATE OR REPLACE FUNCTION app.user_preference_upsert(
    p_username varchar,
    p_key varchar,
    p_value jsonb
)
RETURNS void
LANGUAGE sql
VOLATILE
SECURITY DEFINER
SET search_path = 'pg_catalog,pg_temp'
AS $$
    INSERT INTO auth.user_preferences (
        username,
        preference_key,
        preference_value
    )
    VALUES (
        p_username,
        p_key,
        p_value
    )
    ON CONFLICT (username, preference_key)
    DO UPDATE SET
        preference_value = EXCLUDED.preference_value;
$$;
