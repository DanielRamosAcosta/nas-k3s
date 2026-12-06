---
title: "Reorganizar el almacenamiento de data y cold-data"
status: To Do
priority: 3
labels:
  - kotlin-migration-review
  - storage
  - media
  - security
parent:
references: []
created_date: 2026-12-06 12:00
---

## Description

## 📌 TLDR

Llevar todas las rutas de datos de las apps a la convención del DSL de cdk8s (`/data/<app>/…`, `/cold-data/<app>/…` y la biblioteca compartida `/cold-data/media/…`) y aislar la biblioteca multimedia por tipo de contenido, para que cada *arr solo pueda modificar lo suyo.

## 🎯 Contexto funcional

El DSL de cdk8s deriva las rutas hostPath por convención (`AppData`, `ColdData`, `MediaLibrary`). 27 de las 47 rutas de datos de producción ya la siguen. Las demás se mantienen con `HostPath(...)` explícito y un `// TODO` que apunta a esta tarea.

Además, Deluge, Radarr, Sonarr y Lidarr montan `/cold-data/media` entera con permiso de escritura y el mismo `PUID`. Cualquier *arr puede modificar contenido que no es suyo (por ejemplo, Sonarr borrando películas).

Esto se dejó fuera de la migración a cdk8s a propósito: no es un renombrado inofensivo, sino **mover datos en el disco del NAS**.

## ⚙️ Contexto técnico

**Rutas fuera de la convención** (`/data/<app>` o `/cold-data/<app>`):

| App | Hoy | Con la convención |
|---|---|---|
| deluge, lidarr, prowlarr, radarr, slskd, sonarr | `/data/arr/<app>` | `/data/<app>` |
| postgres | `/cold-data/postgres-backups` | `/cold-data/postgres/backups` |
| jdownloader | `/cold-data/downloads` | ¿`/cold-data/jdownloader/downloads` o almacenamiento compartido? |
| facturascripts | `/cold-data/contabilidad` | ¿`/cold-data/facturascripts/contabilidad` o almacenamiento compartido? |
| matrix | `/cold-data/synapse/media` | `/cold-data/matrix/synapse/media` (decidir al portar Matrix) |

`contabilidad` y `downloads` probablemente se usan desde fuera del clúster (Samba corre en el host), y su nombre actual describe bien lo que son. Valorar si tratarlos como almacenamiento compartido, igual que la biblioteca, en lugar de asignarlos a una app.

**Aislar la biblioteca:** hoy los hardlinks funcionan porque Deluge y los *arr montan la misma raíz (`/cold-data/media`) en la misma ruta (`/data`). Un hardlink solo funciona dentro de un mismo montaje. La alternativa es organizar por tipo de contenido, con descargas y biblioteca dentro de cada tipo:

```
/cold-data/media/
├── movies/{downloads,library}   ← Radarr monta solo /movies
├── tv/{downloads,library}       ← Sonarr monta solo /tv
└── music/{downloads,library}    ← Lidarr monta solo /music
```

Deluge seguiría viéndolo todo (descarga de todo), salvo que se separe por categorías. slskd monta hoy `library/all`, `downloads` e `incomplete` por separado, así que entre ellos no hay hardlinks (mover es copiar y borrar).

**Puntos delicados:**
- **snapper/btrfs:** `/cold-data` tiene snapshots de snapper. Hay que revisar subvolúmenes, configuración y retención antes de mover nada, para no romper los snapshots ni duplicar espacio.
- Los `mv` dentro de un mismo disco son instantáneos, pero hay que parar cada app mientras se mueve.
- Las rutas también viven fuera del repo: carpetas raíz y rutas del cliente de descarga en las bases de datos de cada *arr, comparticiones de Samba en el host y scripts de copia del host.
- Jellyfin, Navidrome, beets y slskd leen la biblioteca y hay que revisarlos.

Código afectado (rama cdk8s): las apps con `HostPath(...)` explícito marcadas con `// TODO [[Reorganizar el almacenamiento de data y cold-data]]`, y los helpers `AppData`/`ColdData`/`MediaLibrary` de `dsl/pod/Mounts.kt`.

## Acceptance Criteria

- [ ] #1 Plan de la nueva estructura validado contra la configuración de snapper/btrfs (subvolúmenes, snapshots y retención) antes de mover nada
- [ ] #2 Rutas de las apps en la convención: config de los *arr en `/data/<app>`, backups de Postgres en `/cold-data/postgres/backups`, y decisión tomada (y aplicada) para `contabilidad`, `downloads` y `synapse/media`
- [ ] #3 Radarr, Sonarr y Lidarr montan solo su tipo de contenido y los hardlinks siguen funcionando (comprobado con una descarga real por tipo)
- [ ] #4 Carpetas raíz y rutas del cliente de descarga de cada *arr apuntando a la nueva estructura
- [ ] #5 Jellyfin, Navidrome, beets, slskd y Samba funcionando con la nueva estructura, y los snapshots de snapper cubriendo todo el contenido
- [ ] #6 Sin `HostPath(...)` explícito para datos de apps en el código de cdk8s (solo rutas del sistema), y sin `// TODO` de esta tarea

## Implementation Plan

## Implementation Notes
