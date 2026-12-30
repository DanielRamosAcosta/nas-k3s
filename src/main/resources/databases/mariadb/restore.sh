#!/bin/bash
set -euo pipefail

# Último paso del restore: carga en TARGET_DB el volcado que ha sacado fetch-dump.sh.
# Las comprobaciones y el dump de seguridad ya los ha hecho pre-restore.sh.

: "${MYSQL_HOST:?Variable MYSQL_HOST es requerida}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# TARGET_DB, SOURCE_DB y DUMP_SEL, resueltos por pre-restore.sh.
. "$DUMPS_DIR/restore.env"

DUMP_FILE="$DUMPS_DIR/restore.sql"
# El volumen temporal no se borra hasta que se borra el pod.
trap 'rm -f "$DUMP_FILE"' EXIT

MARIADB=(mariadb -h "$MYSQL_HOST" -u root)

# --- Restore ---
echo "==> Restaurando $SOURCE_DB ($DUMP_SEL) sobre $TARGET_DB..."
"${MARIADB[@]}" -e "CREATE DATABASE IF NOT EXISTS \`$TARGET_DB\`"
"${MARIADB[@]}" "$TARGET_DB" < "$DUMP_FILE"
echo "==> Restore de $TARGET_DB completado"
