#!/usr/bin/env bash
set -euo pipefail

export PGHOST="${DT_DB_HOST:?}"
export PGPORT="${DT_DB_PORT:?}"
export PGDATABASE="${DT_DB_NAME:?}"
export PGUSER="${DT_DB_CIF_IMPORTER_USER:?}"

export PGPASSWORD="$(cat \
    "${CREDENTIALS_DIRECTORY:?}/db-password")"

psql -X -w -v ON_ERROR_STOP=1 \
    -c "SELECT current_database(), current_user, session_user;"

unset PGPASSWORD
