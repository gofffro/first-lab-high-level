#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

release="$root_dir/out/release"
mkdir -p "$release"
cp "$root_dir/app.jar" "$release/app.jar"
git -C "$root_dir" rev-parse HEAD > "$release/commit.txt"

# Use a directory without lib/ to prove that the release JAR is self-contained.
cd "$release"
app_jar="$release/app.jar"
probe_dir="$(mktemp -d "$release/probe.XXXXXX")"
export APP_DB_PATH="$(absolute_native_path "$probe_dir/demo")"
export APP_LOG_FILE="$(absolute_native_path "$release/test.log")"
java -jar app.jar --login alice --password qwerty --action read --resource A.B.C --volume 10
sha256sum app.jar commit.txt > SHA256SUMS
