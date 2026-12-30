#!/bin/bash
set -euo pipefail

# Último paso del restore: carga en TARGET_DB el volcado que ha sacado fetch-dump.sh.
# Las comprobaciones y el dump de seguridad ya los ha hecho pre-restore.sh.

: "${PGHOST:?Variable PGHOST es requerida}"
PGPORT="${PGPORT:-5432}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# TARGET_DB, SOURCE_DB y DUMP_SEL, resueltos por pre-restore.sh.
. "$DUMPS_DIR/restore.env"

DUMP_FILE="$DUMPS_DIR/restore.sql"
# El volumen temporal no se borra hasta que se borra el pod.
trap 'rm -f "$DUMP_FILE"' EXIT

PSQL=(psql -h "$PGHOST" -p "$PGPORT" -U postgres)

# --- Restore atómico. El sed reescribe el search_path vacío que pg_dump
# emite al principio del dump por 'public, pg_catalog': sin él, las funciones de
# las extensiones (vchord/vector) no se resuelven durante el restore. Es el fix
# oficial de immich y aplica a todas las BBDD (todas llevan esas extensiones).
# --single-transaction + ON_ERROR_STOP=on → todo o nada (rollback si falla). ---
SEARCH_PATH_SED="s/SELECT pg_catalog.set_config('search_path', '', false);/SELECT pg_catalog.set_config('search_path', 'public, pg_catalog', true);/g"
echo "==> Restaurando $SOURCE_DB ($DUMP_SEL) sobre $TARGET_DB (single-transaction)..."
sed "$SEARCH_PATH_SED" "$DUMP_FILE" | "${PSQL[@]}" -d "$TARGET_DB" --single-transaction --set ON_ERROR_STOP=on
echo "==> Restore aplicado sin errores"

# --- REINDEX de los índices vchord solo para immich (el restore no los deja
# necesariamente utilizables sin reconstruir). ---
if [[ "$SOURCE_DB" == "immich" ]]; then
  echo "==> immich: REINDEX face_index / clip_index"
  "${PSQL[@]}" -d "$TARGET_DB" --set ON_ERROR_STOP=on -c "REINDEX INDEX face_index;" -c "REINDEX INDEX clip_index;"
  echo "==> REINDEX completado"
fi

echo "==> Restore de $TARGET_DB completado"
