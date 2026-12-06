#!/usr/bin/env bash
# Builds (or re-runs the setup of) the database for one environment.
# Reads names from the environment's config, then runs 501_driver.sql with the
# right -v settings, so you never type them by hand.
#
# Usage:  ./000_build_db.sh dev|prod
#
# Needs:  $DT_CONFIG_DIR/<env>/pipeline.env   (already exists: DB name, host, runtime + importer users)
#         $DT_CONFIG_DIR/<env>/bootstrap.env  (new, see below)
#
# bootstrap.env (names only, no passwords):
#   DT_DB_OWNER_ROLE=dt_dev_owner
#   DT_DB_ADMIN_ROLE=dt_dev_admin
#   DT_DB_BOOTSTRAP_USER=postgres      # a superuser, used only for this build
#
# Optional: DT_SQL_DIR (where 501_driver.sql lives; default ../sql beside this script)
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
die() { echo "$*" >&2; exit 1; }

ENVIRONMENT="${1:-}"
case "$ENVIRONMENT" in
    dev|prod) ;;
    *) die "Specify environment: dev or prod" ;;
esac

DT_CONFIG_DIR="${DT_CONFIG_DIR:-/srv/data/workspace/DT.App/DT.CifReader/config}"
export DT_CONFIG_DIR

for f in "$DT_CONFIG_DIR/$ENVIRONMENT/pipeline.env" "$DT_CONFIG_DIR/$ENVIRONMENT/bootstrap.env"; do
    [[ -f "$f" ]] || die "Missing config file: $f"
done

set -a
source "$DT_CONFIG_DIR/$ENVIRONMENT/pipeline.env"
source "$DT_CONFIG_DIR/$ENVIRONMENT/bootstrap.env"
set +a

need() { [[ -n "${!1:-}" ]] || die "$1 is not set in the $ENVIRONMENT config"; }
for v in DT_DB_HOST DT_DB_PORT DT_DB_NAME DT_DB_USER DT_DB_CIF_IMPORTER_USER \
         DT_DB_OWNER_ROLE DT_DB_ADMIN_ROLE DT_DB_BOOTSTRAP_USER; do
    need "$v"
    [[ "${!v}" =~ ^[A-Za-z0-9_.-]+$ ]] || die "Unexpected characters in $v: ${!v}"
done

OWNER="$DT_DB_OWNER_ROLE"; ADMIN="$DT_DB_ADMIN_ROLE"
RUNTIME="$DT_DB_USER";     IMPORTER="$DT_DB_CIF_IMPORTER_USER"

SQL_DIR="$(realpath -m -- "${DT_SQL_DIR:-$SCRIPT_DIR/../database}")"
[[ -f "$SQL_DIR/001_driver.sql" ]] || die "001_driver.sql not found in $SQL_DIR (set DT_SQL_DIR)"

cat <<INFO
Environment:     $ENVIRONMENT
Server:          $DT_DB_HOST:$DT_DB_PORT
Database:        $DT_DB_NAME
Connecting as:   $DT_DB_BOOTSTRAP_USER
Roles:           owner=$OWNER  admin=$ADMIN  runtime=$RUNTIME  importer=$IMPORTER
SQL folder:      $SQL_DIR
INFO

if [[ "$ENVIRONMENT" == "prod" ]]; then
    read -rp "This targets PRODUCTION. Type 'prod' to continue: " answer
    [[ "$answer" == "prod" ]] || die "Cancelled."
fi

export PGHOST="$DT_DB_HOST" PGPORT="$DT_DB_PORT" PGUSER="$DT_DB_BOOTSTRAP_USER"

# Ask for the superuser password once (held only for this run).
# Press Enter to rely on ~/.pgpass or local peer authentication instead.
read -rsp "Password for $DT_DB_BOOTSTRAP_USER (Enter to skip): " pw; echo
if [[ -n "$pw" ]]; then export PGPASSWORD="$pw"; fi
unset pw

# Create the database if it isn't there yet
exists="$(psql -X -At -d postgres -v db="$DT_DB_NAME" <<< "SELECT 1 FROM pg_database WHERE datname = :'db';")"
if [[ "$exists" != "1" ]]; then
    read -rp "Database $DT_DB_NAME does not exist. Create it? [y/N] " yn
    [[ "$yn" == [yY] ]] || die "Cancelled."
    psql -X -q -v ON_ERROR_STOP=1 -d postgres -v db="$DT_DB_NAME" <<< 'CREATE DATABASE :"db";'
fi

echo "Running 001_driver.sql ..."
psql -X -v ON_ERROR_STOP=1 -d "$DT_DB_NAME" \
    -v owner_role="$OWNER" \
    -v admin_role="$ADMIN" \
    -v runtime_role="$RUNTIME" \
    -v importer="$IMPORTER" \
    -f "$SQL_DIR/001_driver.sql"

cat <<NEXT

Build complete. The login roles exist but have no passwords yet.
NEXT

if [[ -n "${DT_CIF_CREDENTIALS:-}" && -x "$SCRIPT_DIR/set_db_password.sh" ]]; then
    read -rp "Set the runtime and importer passwords now? [y/N] " yn
    if [[ "$yn" == [yY] ]]; then
        export PGDATABASE="$DT_DB_NAME"
        "$SCRIPT_DIR/set_db_password.sh" "$RUNTIME"  "$DT_CIF_CREDENTIALS/db-password"
        "$SCRIPT_DIR/set_db_password.sh" "$IMPORTER" "$DT_CIF_CREDENTIALS/cif-importer-db-password"
    fi
fi
echo "Done."
