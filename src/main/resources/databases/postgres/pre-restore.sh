#!/bin/bash
set -euo pipefail

# Primer paso del restore de un dump lógico: comprobaciones y dump de seguridad.
# Se dispara con:
#   kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/postgres-restore
# Los parámetros se derivan del NOMBRE del pod (downward API POD_NAME), o se
# fuerzan por env var (prioridad sobre el nombre, para pruebas).
#
# Restaura SOBRE la BBDD existente a propósito: un pg_dump por-BBDD NO incluye
# roles/globals ni las propiedades a nivel de BBDD (colación C, template, ACLs
# de create-user.sh), así que se asume que la BBDD y su role ya existen con la
# colación/permisos correctos. PGPASSWORD llega de postgres-sealed-secret (POSTGRES_PASSWORD).

: "${PGHOST:?Variable PGHOST es requerida}"
PGPORT="${PGPORT:-5432}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# Los volcados llevan hashes de contraseñas y tokens de las apps.
umask 077

# --- Resolución de parámetros (env > nombre del pod) ---
# El pod es restore-<db>-<selector>[-<hash>]. Los nombres de BBDD son un solo
# token sin guiones y el selector (latest|YYYYMMDD) tampoco lleva guiones, así
# que el hash final del pod cae en el campo descartado.
if [[ -z "${TARGET_DB:-}" || -z "${DUMP_SEL:-}" ]]; then
  : "${POD_NAME:?POD_NAME requerido (downward API) cuando no se pasa TARGET_DB/DUMP_SEL por env}"
  IFS=- read -r _prefix parsed_db parsed_sel _rest <<< "$POD_NAME"
  TARGET_DB="${TARGET_DB:-$parsed_db}"
  DUMP_SEL="${DUMP_SEL:-$parsed_sel}"
fi
SOURCE_DB="${SOURCE_DB:-$TARGET_DB}"
DUMP_SEL="${DUMP_SEL:-latest}"

: "${TARGET_DB:?No se pudo determinar TARGET_DB (ni por env ni del nombre del pod)}"

echo "==> Restore: TARGET_DB=$TARGET_DB SOURCE_DB=$SOURCE_DB DUMP_SEL=$DUMP_SEL"

PSQL=(psql -h "$PGHOST" -p "$PGPORT" -U postgres)

# Un pod recién creado tarda unos segundos en tener abierta la conexión con el servidor.
for _ in {1..30}; do
  pg_isready -q -h "$PGHOST" -p "$PGPORT" && break
  sleep 1
done

# --- Guardrail: abortar si hay conexiones externas al TARGET_DB (antes del
# pre-restore dump). No se cuenta a sí mismo (pid <> pg_backend_pid) y solo
# mira client backends (las apps dejan application_name vacío). FORCE=yes salta.
CONNS=$("${PSQL[@]}" -Atc \
  "SELECT count(*) FROM pg_stat_activity WHERE datname='$TARGET_DB' AND pid <> pg_backend_pid() AND backend_type = 'client backend'")
echo "==> Conexiones externas a $TARGET_DB: $CONNS"
if [[ "$CONNS" -gt 0 && "${FORCE:-no}" != "yes" ]]; then
  echo "!!! ABORTA: $TARGET_DB tiene $CONNS conexiones activas. Para la app (scale --replicas=0) o usa FORCE=yes." >&2
  exit 1
fi

# --- Dump de seguridad pre-restore (undo); lo guarda fetch-dump.sh. ---
PRE_DIR="$DUMPS_DIR/pre-restore"
mkdir -p "$PRE_DIR"
PRE_FILE="$PRE_DIR/$TARGET_DB.sql"
echo "==> Pre-restore dump de $TARGET_DB -> $PRE_FILE"
pg_dump -h "$PGHOST" -p "$PGPORT" -U postgres --clean --if-exists --dbname "$TARGET_DB" > "$PRE_FILE"
echo "==> Pre-restore dump listo ($(du -h "$PRE_FILE" | cut -f1))"

# --- Para los pasos siguientes ---
cat > "$DUMPS_DIR/restore.env" <<EOF
TARGET_DB='$TARGET_DB'
SOURCE_DB='$SOURCE_DB'
DUMP_SEL='$DUMP_SEL'
EOF
