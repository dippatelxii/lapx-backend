#!/usr/bin/env bash
# Step 2: store a merged CSV in PostgreSQL (laptops table).
#
#   ./scripts/load-db.sh                          # newest data/processed/lapx_merged_*.csv, upsert
#   ./scripts/load-db.sh <file.csv>               # a specific merged file, upsert
#   ./scripts/load-db.sh --replace [<file.csv>]   # empty the laptops table first (also clears wishlists)
#
# upsert = known product URL -> new price; new URL -> inserted.
# DB settings come from application.yml (override with DB_URL / DB_USERNAME / DB_PASSWORD).
set -euo pipefail
cd "$(dirname "$0")/.."

REPLACE=false
FILE=""
for arg in "$@"; do
  case "$arg" in
    --replace) REPLACE=true ;;
    *) FILE="$arg" ;;
  esac
done
if [[ -z "$FILE" ]]; then
  FILE=$(ls -t data/processed/lapx_merged_*.csv 2>/dev/null | grep -v '_rejected' | head -1 || true)
  [[ -n "$FILE" ]] || { echo "No merged CSV found - run ./scripts/merge-csv.sh first"; exit 1; }
fi
[[ -f "$FILE" ]] || { echo "File not found: $FILE"; exit 1; }

source scripts/_build.sh
echo "Loading $FILE (replace=$REPLACE) ..."
java -jar "$JAR" \
  --spring.main.web-application-type=none \
  --spring.main.banner-mode=off \
  --logging.level.root=WARN \
  --lapx.import.file="$FILE" \
  --lapx.import.replace="$REPLACE"
