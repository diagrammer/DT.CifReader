#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"

ENVIRONMENT="${1:-}"
MODE="${2:-}"

# Validate arguments
case "$ENVIRONMENT" in
    dev|prod) ;;
    *)
        echo "Specify environment: dev or prod" >&2
        exit 1
        ;;
esac

case "$MODE" in
    FULL|UPDATE|TEST|CLEAN) ;;
    *)
        echo "Specify mode: FULL, UPDATE, TEST or CLEAN" >&2
        exit 1
        ;;
esac

# Locate environment configuration
DT_CONFIG_DIR="${DT_CONFIG_DIR:-/srv/data/workspace/DT.App/DT.CifReader/config/}"
export DT_CONFIG_DIR
[[ -d "$DT_CONFIG_DIR" ]] || { echo "Config directory not found: $DT_CONFIG_DIR" >&2; exit 1; }

ENV_FILE="$DT_CONFIG_DIR/$ENVIRONMENT/pipeline.env"

[[ -f "$ENV_FILE" ]] || {
    echo "Missing environment file: $ENV_FILE" >&2
    exit 1
}

# Load environment configuration
set -a
source "$ENV_FILE"
set +a

export DT_ENVIRONMENT="$ENVIRONMENT"

# Locate common properties
export DT_CIF_PROPERTIES="$DT_CONFIG_DIR/cif-reader.properties"
export DT_CIF_CONFIG="$DT_CIF_PROPERTIES"

# Load common helpers
source "$SCRIPT_DIR/common/cif_import_common.sh"
source "$SCRIPT_DIR/common/cif_paths.sh"

# Import lock
export CIF_LOCK_FILE="$DT_CIF_ROOT/.cif-import.lock"

# Display configuration
echo "Environment:   $DT_ENVIRONMENT"
echo "Mode:          $MODE"
echo "Database:      $DT_DB_NAME"
echo "CIF root:      $DT_CIF_ROOT"
echo "Properties:    $DT_CIF_PROPERTIES"
echo "Full input:    $CIF_FULL_INPUT"
echo "Full output:   $CIF_FULL_OUTPUT"
echo "Update input:  $CIF_UPDATE_INPUT"
echo "Update output: $CIF_UPDATE_OUTPUT"

# Run Java
[[ -f "$DT_CIF_JAR" ]] || die "JAR not found: $DT_CIF_JAR"

java -jar "$DT_CIF_JAR" "$MODE"

# Apply parsed data to the database.
# Runs the given apply script with the importer's PG* connection settings.
run_apply() {
    local script="$1"; shift
    (
        export PGHOST="$DT_DB_HOST"
        export PGPORT="$DT_DB_PORT"
        export PGDATABASE="$DT_DB_NAME"
        export PGUSER="$DT_DB_CIF_IMPORTER_USER"
        export PGPASSFILE="$DT_CIF_CREDENTIALS/cif-importer.pgpass"

        echo "Database: $PGDATABASE"
        echo "User:     $PGUSER"
        echo "Host:     $PGHOST"

        # Verify database connection
        psql -X -w -c "SELECT current_user;"

        bash "$SCRIPT_DIR/$script" "$@"
    )
}

case "$MODE" in
    FULL)
        echo "Applying FULL import"
        run_apply 101_Full_Import.sh
        ;;
    UPDATE)
        echo "Applying UPDATE import"
        run_apply 201_Apply_Multi_Updates.sh "$DT_DB_NAME"
        ;;
esac
