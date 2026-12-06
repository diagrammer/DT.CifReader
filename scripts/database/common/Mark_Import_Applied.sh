#!/usr/bin/env bash
set -euo pipefail
hash="${1:?Usage: $0 file_hash}"
[[ "$hash" =~ ^[a-fA-F0-9]{64}$ ]] || { echo 'Invalid hash' >&2; exit 1; }
cat <<SQL
DO \$\$
DECLARE updated_count bigint;
BEGIN
 UPDATE cif_import.import_audit SET status = 'APPLIED'
 WHERE file_hash = '$hash' AND status = 'APPLYING';
 GET DIAGNOSTICS updated_count = ROW_COUNT;
 IF updated_count <> 1 THEN
   RAISE EXCEPTION 'Expected one APPLYING audit row, got %', updated_count;
 END IF;
END \$\$;
SQL
