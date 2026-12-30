#!/bin/sh
set -eu

# Copia en caliente de cada base SQLite (`.backup`, la API de backup de SQLite):
# copiar el fichero a pelo mientras la app escribe puede dar una copia corrupta.
# Una base que falla se apunta en $DUMPS_DIR/failed para que backup.sh guarde las
# demás y termine en error.

: "${DATABASES:?Variable DATABASES es requerida}"
: "${DATABASES_DIR:?Variable DATABASES_DIR es requerida}"
: "${DUMPS_DIR:?Variable DUMPS_DIR es requerida}"

# Las copias llevan hashes de contraseñas y tokens de las apps.
umask 077

dump() {
  # sqlite3 crearía una base vacía si el fichero no existiera.
  if [ ! -s "$1" ]; then
    echo "!!! no existe o está vacía: $1" >&2
    return 1
  fi

  sqlite3 -bail "$1" ".timeout 30000" ".backup '$2'" || return 1
  check=$(sqlite3 "$2" "PRAGMA integrity_check;") || return 1
  if [ "$check" != "ok" ]; then
    echo "!!! la copia no pasa integrity_check:" >&2
    echo "$check" | head -5 >&2
    return 1
  fi
}

for database in $DATABASES; do
  app="${database%%/*}"
  echo "==> [$app] copiando $database"
  if dump "$DATABASES_DIR/$database" "$DUMPS_DIR/$app.db"; then
    echo "==> [$app] listo ($(du -h "$DUMPS_DIR/$app.db" | cut -f1))"
  else
    rm -f "$DUMPS_DIR/$app.db"*
    echo "$app" >> "$DUMPS_DIR/failed"
  fi
done
