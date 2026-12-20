#!/bin/bash
set -euo pipefail

# Backup lógico por BBDD (mariadb-dump SQL plano + gzip): permite restaurar UNA
# sola BBDD sin tocar el resto. --single-transaction da un volcado consistente
# de InnoDB sin bloquear a la app.
# MYSQL_PWD llega por el entorno (MYSQL_ROOT_PASSWORD de mariadb-sealed-secret).

: "${MYSQL_HOST:?Variable MYSQL_HOST es requerida}"
: "${LOGICAL_DIR:?Variable LOGICAL_DIR es requerida}"

# Sin --databases: el dump no fija el nombre de la BBDD (ni CREATE DATABASE ni
# USE), así que restore.sh puede cargarlo en cualquier otra.
DUMP=(mariadb-dump -h "$MYSQL_HOST" -u root --single-transaction --routines --triggers --events)

# Descubrimiento dinámico: cualquier BBDD nueva entra sola. Se excluyen las de sistema.
DBS=$(mariadb -h "$MYSQL_HOST" -u root -N -e \
  "SELECT schema_name FROM information_schema.schemata WHERE schema_name NOT IN ('information_schema', 'performance_schema', 'mysql', 'sys')")

echo "==> BBDD a respaldar:"
echo "$DBS" | sed 's/^/    - /'

for db in $DBS; do
  dir="$LOGICAL_DIR/$db"
  ts=$(date +%Y%m%d-%H%M%S)
  final="$dir/$db-$ts.sql.gz"
  tmp="$final.tmp"

  mkdir -p "$dir"
  echo "==> [$db] dump -> $final"

  # .tmp + mv: con pipefail, un fallo de mariadb-dump aborta el script y nunca
  # deja un .sql.gz "válido" a medias.
  "${DUMP[@]}" "$db" | gzip > "$tmp"
  mv "$tmp" "$final"

  echo "==> [$db] listo ($(du -h "$final" | cut -f1))"
done

echo "==> Dump lógico completado para todas las BBDD"
