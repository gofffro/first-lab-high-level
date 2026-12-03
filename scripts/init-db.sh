#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

app_jar="${APP_JAR:-$root_dir/target/app.jar}"
if [ ! -f "$app_jar" ]; then
    echo 'Build the application first: bash scripts/build.sh' >&2
    exit 1
fi
db_path="$(absolute_native_path "${APP_DB_PATH:-$root_dir/data/access}")"
export APP_DB_PATH="$db_path"
exec java -jar "$(native_path "$app_jar")" --init-db
