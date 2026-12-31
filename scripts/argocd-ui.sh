#!/usr/bin/env bash
# Runs Argo CD's UI on this computer, with your own access to the cluster, until you press Ctrl-C.
# `argocd admin dashboard` does not work here: it only finds a Redis in Argo CD's namespace, and
# ours is the shared Valkey.
#
#   scripts/argocd-ui.sh          # http://localhost:8080
#   scripts/argocd-ui.sh 9000     # another port
set -euo pipefail

port="${1:-8080}"
log="$(mktemp)"
pids=()
cleanup() {
  trap - EXIT INT TERM
  kill "${pids[@]}" 2>/dev/null || true
  wait 2>/dev/null || true
  rm -f "$log"
}
trap cleanup EXIT
trap 'exit 0' INT TERM

# Prints the local port it gets for a port of a Service.
forward() {
  local out
  out="$(mktemp)"
  kubectl port-forward --address 127.0.0.1 -n "$1" "svc/$2" ":$3" >"$out" 2>&1 &
  pids+=($!)
  for _ in {1..40}; do
    forwarded="$(sed -nE 's/^Forwarding from 127\.0\.0\.1:([0-9]+).*/\1/p' "$out")"
    [[ -z "$forwarded" ]] || break
    sleep 0.25
  done
  [[ -n "$forwarded" ]] || { cat "$out" >&2; rm -f "$out"; exit 1; }
  rm -f "$out"
}

redis_db="$(kubectl get configmap -n argocd argocd-cmd-params-cm -o jsonpath='{.data.redis\.db}')"
redis_login() {
  kubectl get secret -n argocd argocd-valkey-sealed-secret -o "jsonpath={.data.redis-$1}" | base64 -d
}
REDIS_USERNAME="$(redis_login username)"
REDIS_PASSWORD="$(redis_login password)"
export REDIS_USERNAME REDIS_PASSWORD
forward databases valkey 6379
redis="localhost:$forwarded"
forward argocd argocd-repo-server 8081
repo_server="localhost:$forwarded"

# The variable makes it reach the cluster through the kubeconfig, as it is not inside of it.
ARGOCD_BINARY_NAME=argocd-server ARGOCD_FAKE_IN_CLUSTER=true argocd \
  --kubeconfig "${KUBECONFIG:-$HOME/.kube/config}" --namespace argocd \
  --disable-auth --insecure --address 127.0.0.1 --port "$port" --metrics-port 0 \
  --redis "$redis" --redisdb "$redis_db" --repo-server "$repo_server" >"$log" 2>&1 &
server=$!
pids+=("$server")

for _ in {1..60}; do
  curl -s -o /dev/null "http://localhost:$port" && break
  kill -0 "$server" 2>/dev/null || { cat "$log" >&2; exit 1; }
  sleep 0.5
done
echo "Argo CD: http://localhost:$port (Ctrl-C to stop)"
wait "$server"
