#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common/cif_import_common.sh"
source "$SCRIPT_DIR/common/cif_paths.sh"
ROOT="$CIF_UPDATE_OUTPUT"
DB="${1:?Specify the target database}"
init_import
ROOT="$(realpath -e -- "$ROOT")"
[[ -d "$ROOT" ]] || die "Not a directory: $ROOT"
validate_path "$ROOT"

# Only completed parser output folders are eligible. Audit status is checked below.
find "$ROOT" -mindepth 1 -maxdepth 1 -type d -print0 > "$WORK/folders"
while IFS= read -r -d '' dir; do
    validate_path "$dir"
    [[ "$dir" != *'|'* ]] || die "Unsupported folder name: $dir"
    [[ -f "$dir/hd.csv" && -f "$dir/import_report.json" ]] || die "Incomplete parsed folder: $dir"
    extract="$(extract_date "$dir")"
    printf '%s|%s\n' "$extract" "$dir"
done < "$WORK/folders" > "$WORK/unsorted"
LC_ALL=C sort "$WORK/unsorted" > "$WORK/sorted"

# One extract per day is the sequence rule used by the Java reader.
[[ -z "$(cut -d'|' -f1 "$WORK/sorted" | uniq -d)" ]] || die 'Duplicate extract dates; resolve before applying.'
last="$(query 'SELECT app.cif_import_last_applied_date();')"
[[ "$last" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]] || die 'No applied baseline extract found.'
expected="$(date -d "$last + 1 day" +%F)"
while IFS='|' read -r extract dir; do
    hash="$(read_hash "$dir")"
    status="$(audit_status "$hash" "$extract" U)"
    if [[ "$status" == APPLIED ]]; then
        echo "Already applied: $extract"
        continue
    fi
    [[ "$extract" == "$expected" ]] || die "Invalid sequence: expected $expected, found $extract ($dir)"
    [[ "$status" == PARSED ]] || die "Expected PARSED for $extract, found ${status:-no matching audit row}"
    "$SCRIPT_DIR/202_Update_Import_Locations.sh" "$dir" > "$WORK/locations.sql"
    "$SCRIPT_DIR/203_Update_Import_Schedules.sh" "$dir" > "$WORK/schedules.sql"
    "$SCRIPT_DIR/common/Mark_Import_Applied.sh" "$hash" > "$WORK/audit.sql"
    prepare_audit "$hash" "$extract" U
    apply_transaction "$hash" "$WORK/locations.sql" "$WORK/schedules.sql"
    expected="$(date -d "$extract + 1 day" +%F)"
done < "$WORK/sorted"
echo "Finished available updates. Next expected date: $expected"
