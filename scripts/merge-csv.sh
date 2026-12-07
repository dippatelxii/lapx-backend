#!/usr/bin/env bash
# Step 1: merge the crawlers' CSV files into one clean CSV (no database needed).
#   - data validation with regular expressions   (bad rows -> *_rejected.csv with the reason)
#   - finding patterns with regular expressions  (brand, CPU, RAM, storage, screen, GPU, OS from titles)
#
#   ./scripts/merge-csv.sh                       # every .csv in data/raw/
#   ./scripts/merge-csv.sh a.csv b.csv ...       # specific files
#
# Output: data/processed/lapx_merged_<time>.csv  -> then run ./scripts/load-db.sh
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/_build.sh

INPUTS=("$@")
[[ ${#INPUTS[@]} -gt 0 ]] || INPUTS=(data/raw)

java -Dloader.main=com.lapx.pipeline.MergeTool -cp "$JAR" \
  org.springframework.boot.loader.launch.PropertiesLauncher \
  data/processed "${INPUTS[@]}"
