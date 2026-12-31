#!/usr/bin/env bash
# Makes Argo CD look for changes in the `manifests` branch now, instead of within 3 minutes. Run it
# once the CI has published there. Apps sync by themselves as soon as they see a change.
#
#   scripts/argocd-refresh.sh              # every app
#   scripts/argocd-refresh.sh valkey ...   # only the given apps
set -euo pipefail

apps=("$@")
[[ $# -gt 0 ]] || apps=(--all)
kubectl annotate application -n argocd "${apps[@]}" argocd.argoproj.io/refresh=normal --overwrite
