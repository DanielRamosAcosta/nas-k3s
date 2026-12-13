#!/usr/bin/env bash
# TODO: temporary Tanka → Kotlin migration tooling. Delete the whole migration/ directory (and its
# include in settings.gradle.kts) once the migration is done.
#
# Compares the manifests synthesized by this project against the ones currently
# published on the `manifests` branch (the golden master).
#
#   migration/golden-master.sh              # every app this project generates
#   migration/golden-master.sh valkey ...   # only the given apps
#
# GOLDEN_REF overrides the git ref used as golden master (default: origin/manifests).
set -euo pipefail

cd "$(dirname "$0")/.."
golden_ref="${GOLDEN_REF:-origin/manifests}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

if [[ "$golden_ref" == origin/* ]]; then
  git fetch -q origin "${golden_ref#origin/}"
fi
mkdir -p "$work/golden-raw"
git archive "$golden_ref" | tar -x -C "$work/golden-raw"

rm -rf dist
./gradlew -q synth :migration:run --args="$work/golden-raw $PWD/dist $work/out $*"

status=0
while read -r app; do
  if [[ ! -d "$work/out/golden/$app" ]]; then
    echo "❌ $app: no existe en $golden_ref"
    status=1
  elif [[ ! -d "$work/out/actual/$app" ]]; then
    echo "❌ $app: este proyecto no la genera"
    status=1
  elif diff -ru "$work/out/golden/$app" "$work/out/actual/$app" >"$work/$app.diff" 2>&1; then
    echo "✅ $app"
  else
    echo "❌ $app"
    sed "s|$work/out/||g" "$work/$app.diff"
    status=1
  fi
done <"$work/out/apps.txt"

exit "$status"
