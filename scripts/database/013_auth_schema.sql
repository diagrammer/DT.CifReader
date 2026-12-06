\echo '================================'
\echo '📦 Starting auth schema DB setup'
\echo '================================'

\set ON_ERROR_STOP on
BEGIN;

\echo '🔹 Creating tables'

CREATE TABLE IF NOT EXISTS auth.users (
    username varchar(100) NOT NULL PRIMARY KEY,
    password text NOT NULL,
    enabled  boolean NOT NULL DEFAULT false
);

CREATE TABLE IF NOT EXISTS auth.authorities (
    username  varchar(100) NOT NULL REFERENCES auth.users(username) ON DELETE CASCADE,
    authority varchar(20) NOT NULL,
    CONSTRAINT user_authority UNIQUE (username, authority)
);

CREATE TABLE IF NOT EXISTS auth.user_preferences (
    username varchar(100) NOT NULL
        REFERENCES auth.users(username)
        ON DELETE CASCADE,

    preference_key varchar(100) NOT NULL,
    preference_value jsonb NOT NULL,

    PRIMARY KEY (username, preference_key)
);
COMMIT;
