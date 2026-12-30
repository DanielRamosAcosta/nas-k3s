#!/bin/sh
set -eu

# Segundo paso del restore: guarda en restic el volcado de seguridad que ha hecho
# pre-restore.sh (el "deshacer") y saca el volcado que se va a restaurar.

: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

restic() { command restic --no-cache "$@"; }

# TARGET_DB, SOURCE_DB y DUMP_SEL, resueltos por pre-restore.sh.
. "$DUMPS_DIR/restore.env"

# Primero se saca el volcado: si no existe, se para antes de tocar nada.
set -- --path "$DUMPS_DIR/$SOURCE_DB.sql"
if [ "$DUMP_SEL" != "latest" ]; then
  set -- "$@" --tag "$DUMP_SEL"
fi
echo "==> Volcado de origen: $SOURCE_DB ($DUMP_SEL)"
restic snapshots --latest 1 "$@"
restic dump "$@" latest "$DUMPS_DIR/$SOURCE_DB.sql" > "$DUMPS_DIR/restore.sql"

# En su propia ruta, para que no cuente en la retención de las copias nocturnas.
if [ -e "$DUMPS_DIR/pre-restore/$TARGET_DB.sql" ]; then
  restic backup --tag pre-restore "$DUMPS_DIR/pre-restore/$TARGET_DB.sql"
  rm "$DUMPS_DIR/pre-restore/$TARGET_DB.sql"
fi
