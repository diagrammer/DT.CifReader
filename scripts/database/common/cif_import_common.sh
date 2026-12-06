#!/usr/bin/env bash
# Shared helpers; source from an orchestration script.
die() { echo "$*" >&2; exit 1; }
init_import() {
    local cmd
    for cmd in psql jq flock date realpath; do command -v "$cmd" >/dev/null || die "Missing command: $cmd"; done
    # Both orchestrators must use the same lock path (including across environments).
    LOCK_FILE="${CIF_LOCK_FILE:-/var/lock/cif-update.lock}"
    exec 9>>"$LOCK_FILE"
    flock -n 9 || die 'Another CIF application is running.'
    WORK="$(mktemp -d)"
    trap 'rm -rf -- "$WORK"' EXIT
    trap 'exit 130' INT
    trap 'exit 143' TERM
}

query() {
    psql -X -w -d "$DB" -v ON_ERROR_STOP=1 -At -c "$1"
}

validate_path() {
    # Paths are embedded in psql copy commands by the original SQL generators.
    [[ "$1" != *"'"* && "$1" != *\\* && "$1" != *$'\n'* && "$1" != *$'\r'* ]] || die "Unsupported path: $1"
}

extract_date() {
    local raw iso
    raw="$(sed -n '2p' "$1/hd.csv" | cut -d',' -f3)" || return 1
    [[ "$raw" =~ ^[0-9]{6}$ ]] || die "Invalid HD date in $1"
    iso="20${raw:4:2}-${raw:2:2}-${raw:0:2}"
    [[ "$(date -d "$iso" +%F)" == "$iso" ]] || die "Invalid HD date: $iso"
    printf '%s\n' "$iso"
}

read_hash() {
    local hash
    hash="$(jq -er '.hash' "$1/import_report.json")" || return 1
    [[ "$hash" =~ ^[a-fA-F0-9]{64}$ ]] || die "Invalid hash in $1"
    printf '%s\n' "$hash"
}

audit_status() {
    query "SELECT status FROM cif_import.import_audit WHERE file_hash = '$1' AND extract_date = '$2' AND update_ind = '$3';"
}

prepare_audit() {
    local hash="$1" extract="$2" kind="$3" result
    # Only successfully parsed files can enter the application phase.
    result="$(query "WITH changed AS (UPDATE cif_import.import_audit SET status = 'APPLYING' WHERE file_hash = '$hash' AND extract_date = '$extract' AND update_ind = '$kind' AND status = 'PARSED' RETURNING 1) SELECT count(*) FROM changed;")"
    [[ "$result" == 1 ]] || die "Expected one PARSED audit row for $hash; got $result"
}

apply_transaction() {
    local hash="$1"; shift
    local args=() f status
    for f in "$@"; do args+=(-f "$f"); done
    if psql -X -w -d "$DB" -v ON_ERROR_STOP=1 --single-transaction "${args[@]}" -f "$WORK/audit.sql"; then
        echo "Committed CIF import: $hash"
    else
        # A lost connection at COMMIT can make the outcome ambiguous. Never overwrite APPLIED.
        status="$(query "SELECT status FROM cif_import.import_audit WHERE file_hash = '$hash';")" || die 'Cannot establish transaction outcome; inspect audit before retry.'
        if [[ "$status" == APPLIED ]]; then
            echo 'Audit confirms commit despite psql failure.' >&2
        elif [[ "$status" == APPLYING ]]; then
            query "UPDATE cif_import.import_audit SET status = 'FAILED' WHERE file_hash = '$hash' AND status = 'APPLYING';" >/dev/null
            die 'Application failed; inspect logs before resetting audit to PARSED.'
        else
            die "Unexpected audit status after failure: $status"
        fi
    fi
}

get_property() {
    local key="$1"

    awk -F= -v key="$key" '
        $1 == key {
            sub(/^[^=]*=/, "")
            sub(/\r$/, "")
            print
            found = 1
            exit
        }
        END {
            if (!found) exit 1
        }
    ' "$DT_CIF_PROPERTIES"
}
