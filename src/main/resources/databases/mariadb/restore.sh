#!/bin/bash
set -euo pipefail

# Restore de un dump lógico. Se dispara con:
#   kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/mariadb-restore
# Los parámetros se derivan del NOMBRE del pod (downward API POD_NAME), o se
# fuerzan por env var (prioridad sobre el nombre, para pruebas).
#
# El dump no fija el nombre de la BBDD, así que se carga en TARGET_DB (que se crea
# si no existe) aunque venga de otra. Los usuarios y sus GRANTs no van en el dump:
# se asume que el role ya existe (create-user.sh).
# MYSQL_PWD llega de mariadb-sealed-secret (MYSQL_ROOT_PASSWORD).

: "${MYSQL_HOST:?Variable MYSQL_HOST es requerida}"
: "${LOGICAL_DIR:?Variable LOGICAL_DIR es requerida}"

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

# --- Guardrail: abortar si hay conexiones externas al TARGET_DB. No se cuenta a
# sí mismo (id <> CONNECTION_ID()). FORCE=yes salta. ---
CONNS=$("${MARIADB[@]}" -N -e \
  "SELECT count(*) FROM information_schema.processlist WHERE db = '$TARGET_DB' AND id <> CONNECTION_ID()")
echo "==> Conexiones externas a $TARGET_DB: $CONNS"
if [[ "$CONNS" -gt 0 && "${FORCE:-no}" != "yes" ]]; then
  echo "!!! ABORTA: $TARGET_DB tiene $CONNS conexiones activas. Para la app (scale --replicas=0) o usa FORCE=yes." >&2
  exit 1
fi

# --- Localizar el dump de origen ---
if [[ "$DUMP_SEL" == "latest" ]]; then
  DUMP_FILE=$(ls -1 "$LOGICAL_DIR/$SOURCE_DB"/*.sql.gz 2>/dev/null | sort | tail -1 || true)
else
  DUMP_FILE=$(ls -1 "$LOGICAL_DIR/$SOURCE_DB"/*-"$DUMP_SEL"-*.sql.gz 2>/dev/null | sort | tail -1 || true)
fi
: "${DUMP_FILE:?No hay dump para $SOURCE_DB con selector '$DUMP_SEL' en $LOGICAL_DIR/$SOURCE_DB}"
echo "==> Dump de origen: $DUMP_FILE ($(du -h "$DUMP_FILE" | cut -f1))"

# --- (a) Dump de seguridad pre-restore (undo), si la BBDD destino ya existe.
# _pre-restore/ está excluida del pruner GFS → limpieza manual. ---
EXISTS=$("${MARIADB[@]}" -N -e "SELECT count(*) FROM information_schema.schemata WHERE schema_name = '$TARGET_DB'")
if [[ "$EXISTS" -gt 0 ]]; then
  PRE_DIR="$LOGICAL_DIR/$TARGET_DB/_pre-restore"
  mkdir -p "$PRE_DIR"
  PRE_FILE="$PRE_DIR/$TARGET_DB-$(date +%Y%m%d-%H%M%S).sql.gz"
  echo "==> Pre-restore dump de $TARGET_DB -> $PRE_FILE"
  "${DUMP[@]}" "$TARGET_DB" | gzip > "$PRE_FILE.tmp"
  mv "$PRE_FILE.tmp" "$PRE_FILE"
  echo "==> Pre-restore dump listo ($(du -h "$PRE_FILE" | cut -f1))"
else
  echo "==> $TARGET_DB no existe: se crea, sin pre-restore"
fi

# --- (b) Restore ---
echo "==> Restaurando $DUMP_FILE sobre $TARGET_DB..."
"${MARIADB[@]}" -e "CREATE DATABASE IF NOT EXISTS \`$TARGET_DB\`"
gunzip -c "$DUMP_FILE" | "${MARIADB[@]}" "$TARGET_DB"
echo "==> Restore de $TARGET_DB completado"
