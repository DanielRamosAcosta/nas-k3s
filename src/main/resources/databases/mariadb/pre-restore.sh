#!/bin/bash
set -euo pipefail

# Primer paso del restore de un dump lógico: comprobaciones y dump de seguridad.
# Se dispara con:
#   kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/mariadb-restore
# Los parámetros se derivan del NOMBRE del pod (downward API POD_NAME), o se
# fuerzan por env var (prioridad sobre el nombre, para pruebas).
#
# El dump no fija el nombre de la BBDD, así que se carga en TARGET_DB (que se crea
# si no existe) aunque venga de otra. Los usuarios y sus GRANTs no van en el dump:
# se asume que el role ya existe (create-user.sh).
# MYSQL_PWD llega de mariadb-sealed-secret (MYSQL_ROOT_PASSWORD).

: "${MYSQL_HOST:?Variable MYSQL_HOST es requerida}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# Los volcados llevan hashes de contraseñas y tokens de las apps.
umask 077

# --- Resolución de parámetros (env > nombre del pod) ---
# El pod es restore-<db>-<selector>[-<hash>]. Los nombres de BBDD son un solo
# token sin guiones y el selector (latest|YYYYMMDD) tampoco lleva guiones.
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

MARIADB=(mariadb -h "$MYSQL_HOST" -u root)
DUMP=(mariadb-dump -h "$MYSQL_HOST" -u root --single-transaction --routines --triggers --events)

# Un pod recién creado tarda unos segundos en tener abierta la conexión con el servidor.
for _ in {1..30}; do
  mariadb-admin ping --silent -h "$MYSQL_HOST" -u root && break
  sleep 1
done

# --- Guardrail: abortar si hay conexiones externas al TARGET_DB. No se cuenta a
# sí mismo (id <> CONNECTION_ID()). FORCE=yes salta. ---
CONNS=$("${MARIADB[@]}" -N -e \
  "SELECT count(*) FROM information_schema.processlist WHERE db = '$TARGET_DB' AND id <> CONNECTION_ID()")
echo "==> Conexiones externas a $TARGET_DB: $CONNS"
if [[ "$CONNS" -gt 0 && "${FORCE:-no}" != "yes" ]]; then
  echo "!!! ABORTA: $TARGET_DB tiene $CONNS conexiones activas. Para la app (scale --replicas=0) o usa FORCE=yes." >&2
  exit 1
fi

# --- Dump de seguridad pre-restore (undo), si la BBDD destino ya existe; lo guarda fetch-dump.sh. ---
EXISTS=$("${MARIADB[@]}" -N -e "SELECT count(*) FROM information_schema.schemata WHERE schema_name = '$TARGET_DB'")
if [[ "$EXISTS" -gt 0 ]]; then
  PRE_DIR="$DUMPS_DIR/pre-restore"
  mkdir -p "$PRE_DIR"
  PRE_FILE="$PRE_DIR/$TARGET_DB.sql"
  echo "==> Pre-restore dump de $TARGET_DB -> $PRE_FILE"
  "${DUMP[@]}" "$TARGET_DB" > "$PRE_FILE"
  echo "==> Pre-restore dump listo ($(du -h "$PRE_FILE" | cut -f1))"
else
  echo "==> $TARGET_DB no existe: se crea, sin pre-restore"
fi

# --- Para los pasos siguientes ---
cat > "$DUMPS_DIR/restore.env" <<EOF
TARGET_DB='$TARGET_DB'
SOURCE_DB='$SOURCE_DB'
DUMP_SEL='$DUMP_SEL'
EOF
