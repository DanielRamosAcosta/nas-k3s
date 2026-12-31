---
id: doc-13
title: CouchDB — restaurar desde un backup
created_date: '2026-12-31T16:12:51Z'
labels:
  - couchdb
  - restore
  - runbook
---
Restaurar CouchDB, con todos los vaults de Obsidian y sus usuarios, desde su copia nocturna. La hace `couchdb-backup` a la 01:00: restic lee `/data/couchdb` en caliente, como permite [la documentación de CouchDB](https://docs.couchdb.org/en/stable/maintenance/backups.html), y lo guarda en `/cold-data/couchdb/restic`, que conserva 7 diarias, 4 semanales y 6 mensuales.

> Ensayado el 31-12-2026 en un CouchDB temporal: documentos, revisiones, contenido y permisos idénticos a los reales. Los pasos 2 a 4, sobre el CouchDB real, están sin probar.

## 1. Elegir la copia

```bash
# En el NAS; pide la contraseña de restic (la misma que la de Minecraft):
sudo nix shell nixpkgs#restic -c restic -r /cold-data/couchdb/restic snapshots --compact
```

Cada copia lleva su día como etiqueta (`AAAAMMDD`).

## 2. Parar los dispositivos y CouchDB

1. Desactiva la sincronización de LiveSync en todos los dispositivos: si siguen conectados, volverán a subir los cambios que quieres deshacer.
2. Para CouchDB con una PR que ponga `replicas = 0` en su StatefulSet: Argo CD revierte un `kubectl scale`. Comprueba que `couchdb-0` ya no existe:

```bash
kubectl get pods -n databases | grep couchdb-0
```

## 3. Restaurar

En el NAS, como root (`sudo -s`). Se restaura el directorio entero: `_dbs.couch` dice qué ficheros forman cada base.

```bash
new=/data/couchdb-restored
# Para otro día, añadir --tag AAAAMMDD.
nix shell nixpkgs#restic -c restic -r /cold-data/couchdb/restic restore latest:/data --target "$new" --verify

chown -R 40043:40043 "$new"
chmod 750 "$new"

mv /data/couchdb "/data/couchdb-before-restore-$(date +%Y%m%d-%H%M%S)"
mv "$new" /data/couchdb
```

## 4. Arrancar y comprobar

1. Otra PR que quite `replicas = 0`.
2. En cada dispositivo, activa LiveSync y comprueba que están tus notas. Si un dispositivo tiene cambios que no quieres, usa en él la opción de LiveSync que reconstruye la base local desde el servidor.
3. Cuando todo esté bien, borra `/data/couchdb-before-restore-…`.

## Qué tener en cuenta

- El contenido de los vaults va cifrado de extremo a extremo: además de la contraseña de restic hace falta la passphrase de LiveSync de cada vault.
- La copia incluye los usuarios (`_users`). El administrador y la configuración salen del repo.
- Usa la misma versión de CouchDB que hizo la copia, o una posterior.
