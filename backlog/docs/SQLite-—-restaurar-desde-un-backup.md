---
id: doc-12
title: SQLite — restaurar desde un backup
created_date: '2026-12-30T17:49:48Z'
updated_date: '2026-12-30T18:22:32Z'
labels:
  - sqlite
  - restore
  - runbook
---
Restaurar la base SQLite de **una app** (Jellyfin, Navidrome o beets) desde su copia nocturna. La hace `sqlite-backup` a la 01:00 y la guarda en el repositorio restic `/cold-data/sqlite/restic`, que conserva 7 diarias, 4 semanales y 6 mensuales.

> **Pendiente de probar en real** (NASKS-149.1). Quitar este aviso al hacerlo.

| App | Base | Propietario |
|---|---|---|
| jellyfin | `/data/jellyfin/config/data/jellyfin.db` | `1000:100` |
| navidrome | `/data/navidrome/data/navidrome.db` | `0:0` |
| beets | `/data/beets/data/library.db` | `1000:100` |

## 1. Elegir la copia

```bash
# En el NAS; pide la contraseña de restic (la misma que la de Minecraft):
sudo nix shell nixpkgs#restic -c restic -r /cold-data/sqlite/restic snapshots --compact --path /dumps/<app>.db
```

Para elegir un día concreto, fíjate en su etiqueta (`AAAAMMDD`).

## 2. Parar la app

Con una PR que ponga `replicas = 0` en su Deployment: Argo CD revierte un `kubectl scale`. Comprueba que ya no queda ningún pod:

```bash
kubectl get pods -n media -l name=<app>
```

## 3. Restaurar

En el NAS, como root (`sudo -s`), con los valores de la tabla:

```bash
db=/data/navidrome/data/navidrome.db
owner=0:0
app=navidrome

# Sacar la copia y comprobarla antes de tocar nada. Para otro día, añadir --tag AAAAMMDD.
copy=$(mktemp)
nix shell nixpkgs#restic -c restic -r /cold-data/sqlite/restic dump --path "/dumps/$app.db" latest "/dumps/$app.db" > "$copy"
nix shell nixpkgs#sqlite -c sqlite3 "$copy" 'PRAGMA integrity_check;'   # tiene que decir ok

# La base actual y sus ficheros auxiliares se apartan juntos: un -wal viejo corrompería la restaurada.
old="$(dirname "$db")/before-restore-$(date +%Y%m%d-%H%M%S)"
mkdir "$old"
for f in "$db" "$db-wal" "$db-shm" "$db-journal"; do
  if [ -e "$f" ]; then mv "$f" "$old/"; fi
done

mv "$copy" "$db"
chown "$owner" "$db"
chmod 644 "$db"
```

## 4. Arrancar y comprobar

Otra PR que quite `replicas = 0`. Entra en la app, comprueba que están tus datos y borra después la carpeta `before-restore-…`.

## Qué no incluye la copia

- **Jellyfin**: las bibliotecas (`config/root`), los ajustes, los plugins (incluido el login con Authelia) y las imágenes. Sin esos ficheros, la base no basta para recuperarlo entero.
- **Navidrome**: el plugin de login con Authelia (ver la guía «Plugin OIDC de Navidrome») y las carátulas.
- **beets**: nada más; su configuración está en el repo.

La versión de la app debe ser igual o posterior a la que hizo la copia: una versión anterior puede no entender el esquema.
