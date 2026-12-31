#!/bin/sh
set -eu

# Guarda en restic los volcados que deja el dump.sh de cada servidor, un snapshot por
# BBDD: restic aplica la retención a cada ruta por separado. Las BBDD que dump.sh no
# pudo volcar están en $DUMPS_DIR/failed: se guardan las demás y se termina en error.
# Con DATA_DIR en lugar de DUMPS_DIR, guarda ese directorio entero en un snapshot.

: "${DATA_DIR:=}"
[ -n "$DATA_DIR" ] || : "${DUMPS_DIR:?Variable DUMPS_DIR o DATA_DIR es requerida}"

restic() { command restic --no-cache "$@"; }

# El repositorio solo se crea si no existe (código 10): con otro error, no tocar nada.
code=0
restic cat config > /dev/null || code=$?
case "$code" in
  0) ;;
  10) restic init ;;
  *) exit "$code" ;;
esac

# La etiqueta con el día es la que usa fetch-dump.sh para elegir el volcado.
today=$(date +%Y%m%d)
if [ -n "$DATA_DIR" ]; then
  restic backup --tag "$today" "$DATA_DIR"
else
  for dump in "$DUMPS_DIR"/*.sql "$DUMPS_DIR"/*.db; do
    [ -e "$dump" ] || continue
    restic backup --tag "$today" "$dump"
    # El volumen temporal no se borra hasta que se borra el pod.
    rm "$dump"
  done
fi

# Alineada con la retención de snapper (~6 meses).
restic forget --keep-daily 7 --keep-weekly 4 --keep-monthly 6 --prune
restic check

if [ -z "$DATA_DIR" ] && [ -e "$DUMPS_DIR/failed" ]; then
  echo "!!! Sin copia nueva de: $(tr '\n' ' ' < "$DUMPS_DIR/failed")" >&2
  exit 1
fi
echo "==> Copia completada"
