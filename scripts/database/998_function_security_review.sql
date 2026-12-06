WITH function_security AS (
    SELECT
        p.oid::regprocedure AS function_name,
        pg_get_userbyid(p.proowner) AS owner,
        p.prosecdef AS security_definer,
        has_function_privilege(
            'app_runtime', p.oid, 'EXECUTE'
        ) AS runtime_execute,
        EXISTS (
            SELECT 1
            FROM aclexplode(
                COALESCE(
                    p.proacl,
                    acldefault('f', p.proowner)
                )
            ) AS acl
            WHERE acl.grantee = 0
              AND acl.privilege_type = 'EXECUTE'
        ) AS public_execute,
        COALESCE(
            (
                SELECT cfg.option
                FROM unnest(p.proconfig) AS cfg(option)
                WHERE cfg.option LIKE 'search_path=%'
                LIMIT 1
            ),
            ''
        ) AS search_path
    FROM pg_proc p
    JOIN pg_namespace n
        ON n.oid = p.pronamespace
    WHERE n.nspname = 'app'
      AND p.prokind = 'f'
)
SELECT
    *,
    CASE
        WHEN owner <> 'app_owner'
            THEN 'WRONG OWNER'
        WHEN NOT security_definer
            THEN 'NOT SECURITY DEFINER'
        WHEN NOT runtime_execute
            THEN 'RUNTIME ACCESS MISSING'
        WHEN public_execute
            THEN 'PUBLIC ACCESS ENABLED'
        WHEN search_path <> 'search_path=pg_catalog, pg_temp'
            THEN 'CHECK SEARCH PATH'
        ELSE 'OK'
    END AS security_status
FROM function_security
ORDER BY security_status, function_name;
