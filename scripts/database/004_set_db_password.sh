#!/usr/bin/env bash
# Sets a database role's password AND writes it to a credentials file,
# so the two always match. The password is never put on a command line,
# so it does not appear in shell history or in `ps`.
#
# Usage:  ./set_db_password.sh ROLE_NAME CREDENTIAL_FILE
# e.g.    ./set_db_password.sh dt_dev_cif_importer /path/to/credentials/cif-importer-db-password
#
# Run as a Postgres account allowed to change roles (superuser or CREATEROLE).
# Connection settings come from the usual PGHOST / PGPORT / PGUSER / PGDATABASE.
set -euo pipefail

ROLE="${1:?Usage: $0 ROLE_NAME CREDENTIAL_FILE}"
FILE="${2:?Usage: $0 ROLE_NAME CREDENTIAL_FILE}"

[[ "$ROLE" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]] || { echo "Unexpected characters in role name: $ROLE" >&2; exit 1; }
[[ -d "$(dirname -- "$FILE")" ]] || { echo "Folder does not exist: $(dirname -- "$FILE")" >&2; exit 1; }

if [[ -e "$FILE" ]]; then
    read -rp "$FILE already exists. Replace it? [y/N] " yn
    [[ "$yn" == [yY] ]] || { echo "Cancelled."; exit 1; }
fi

read -rsp "New password for $ROLE (press Enter to generate a random one): " PW; echo
if [[ -z "$PW" ]]; then
    PW="$(openssl rand -hex 24)"
    echo "Generated a random password."
else
    read -rsp "Repeat it: " PW2; echo
    [[ "$PW" == "$PW2" ]] || { echo "Passwords do not match." >&2; exit 1; }
fi
[[ "$PW" != *$'\n'* ]] || { echo "Password must be a single line." >&2; exit 1; }

umask 077
TMP="$(mktemp "$FILE.XXXXXX")"
trap 'rm -f -- "$TMP"' EXIT
printf '%s' "$PW" > "$TMP"          # no trailing newline

# printf is a shell builtin and the SQL goes in on stdin, so the password is never an argument.
# Single quotes inside the password are doubled, as SQL requires.
printf 'ALTER ROLE "%s" PASSWORD '\''%s'\'';\n' "$ROLE" "${PW//\'/\'\'}" \
    | psql -X -q -v ON_ERROR_STOP=1 -d "${PGDATABASE:-postgres}"

mv -- "$TMP" "$FILE"
trap - EXIT
echo "Done: password set for $ROLE and saved to $FILE (mode $(stat -c %a "$FILE"))."
