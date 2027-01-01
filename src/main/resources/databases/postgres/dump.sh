#!/bin/bash
set -euo pipefail

# Volcado lógico por BBDD (pg_dump, SQL plano): permite restaurar UNA sola
# BBDD sin tocar el resto del clúster.
# PGPASSWORD llega por el entorno (POSTGRES_PASSWORD de postgres-sealed-secret).

: "${PGHOST:?Variable PGHOST es requerida}"
PGPORT="${PGPORT:-5432}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# Los volcados llevan hashes de contraseñas y tokens de las apps.
umask 077

# Un pod recién creado tarda unos segundos en tener abierta la conexión con el servidor.
for _ in {1..30}; do
  pg_isready -q -h "$PGHOST" -p "$PGPORT" && break
  sleep 1
done

# Descubrimiento dinámico: cualquier BBDD nueva del clúster entra sola, sin editar
# el script. Se excluyen templates y la BBDD administrativa 'postgres'.
DBS=$(psql -h "$PGHOST" -p "$PGPORT" -U postgres -Atc \
  "SELECT datname FROM pg_database WHERE NOT datistemplate AND datname NOT IN ('postgres')")

echo "==> BBDD a respaldar:"
echo "$DBS" | sed 's/^/    - /'

for db in $DBS; do
  echo "==> [$db] volcando"
  # Un volcado a medias no se guarda: se apunta para que backup.sh termine en error.
  if pg_dump -h "$PGHOST" -p "$PGPORT" -U postgres --clean --if-exists --dbname "$db" > "$DUMPS_DIR/$db.sql"; then
    echo "==> [$db] listo ($(du -h "$DUMPS_DIR/$db.sql" | cut -f1))"
  else
    rm -f "$DUMPS_DIR/$db.sql"
    echo "$db" >> "$DUMPS_DIR/failed"
  fi
done
