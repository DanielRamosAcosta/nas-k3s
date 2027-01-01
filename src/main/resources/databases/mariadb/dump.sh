#!/bin/bash
set -euo pipefail

# Volcado lógico por BBDD (mariadb-dump, SQL plano): permite restaurar UNA
# sola BBDD sin tocar el resto. --single-transaction da un volcado consistente
# de InnoDB sin bloquear a la app.
# MYSQL_PWD llega por el entorno (MYSQL_ROOT_PASSWORD de mariadb-sealed-secret).

: "${MYSQL_HOST:?Variable MYSQL_HOST es requerida}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# Los volcados llevan hashes de contraseñas y tokens de las apps.
umask 077

# Sin --databases: el dump no fija el nombre de la BBDD (ni CREATE DATABASE ni
# USE), así que restore.sh puede cargarlo en cualquier otra.
DUMP=(mariadb-dump -h "$MYSQL_HOST" -u root --single-transaction --routines --triggers --events)

# Un pod recién creado tarda unos segundos en tener abierta la conexión con el servidor.
for _ in {1..30}; do
  mariadb-admin ping --silent -h "$MYSQL_HOST" -u root && break
  sleep 1
done

# Descubrimiento dinámico: cualquier BBDD nueva entra sola. Se excluyen las de sistema.
DBS=$(mariadb -h "$MYSQL_HOST" -u root -N -e \
  "SELECT schema_name FROM information_schema.schemata WHERE schema_name NOT IN ('information_schema', 'performance_schema', 'mysql', 'sys')")

echo "==> BBDD a respaldar:"
echo "$DBS" | sed 's/^/    - /'

for db in $DBS; do
  echo "==> [$db] volcando"
  # Un volcado a medias no se guarda: se apunta para que backup.sh termine en error.
  if "${DUMP[@]}" "$db" > "$DUMPS_DIR/$db.sql"; then
    echo "==> [$db] listo ($(du -h "$DUMPS_DIR/$db.sql" | cut -f1))"
  else
    rm -f "$DUMPS_DIR/$db.sql"
    echo "$db" >> "$DUMPS_DIR/failed"
  fi
done
