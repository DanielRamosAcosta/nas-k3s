#!/usr/bin/env bash
# Checks that the manifests this project synthesizes match the ones published on the `manifests`
# branch, i.e. what is deployed. A refactor must leave every app ✅; an intended change shows up as
# the diff of the apps it touches.
#
#   scripts/golden-master.sh              # every app this project generates
#   scripts/golden-master.sh valkey ...   # only the given apps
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
golden="$work/golden"
mkdir -p "$golden"
git archive "$golden_ref" | tar -x -C "$golden"

rm -rf dist
./gradlew -q synth
actual="$PWD/dist"

# TODO: while `manifests` is still published by Tanka, both sides are normalized to hide its
# artifacts. Drop this block together with the migration/ directory.
if [[ -d migration ]]; then
  ./gradlew -q :migration:run --args="$golden $actual $work/normalized $*"
  golden="$work/normalized/golden"
  actual="$work/normalized/actual"
fi

if [[ $# -gt 0 ]]; then
  apps=("$@")
else
  apps=($(ls "$actual"))
fi

status=0
for app in "${apps[@]}"; do
  if [[ ! -d "$golden/$app" ]]; then
    echo "❌ $app: no existe en $golden_ref"
    status=1
  elif [[ ! -d "$actual/$app" ]]; then
    echo "❌ $app: este proyecto no la genera"
    status=1
  elif diff -ru "$golden/$app" "$actual/$app" >"$work/$app.diff" 2>&1; then
    echo "✅ $app"
  else
    echo "❌ $app"
    sed -e "s|$golden/||g" -e "s|$actual/||g" "$work/$app.diff"
    status=1
  fi
done

exit "$status"
