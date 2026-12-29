---
id: NASKS-143
title: Correr grimmory como uid 1000 en vez de root
status: Done
assignee: []
created_date: 2026-12-08 18:20
labels:
  - grimmory
  - security
dependencies: []
references:
  - doc-8
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

grimmory corre como root (`USER_ID/GROUP_ID: 0`). Pasa al uid/gid por defecto de la imagen (1000) y se cambia el dueño de sus datos en el host.

## 🎯 Contexto funcional

Regla `runAsUser` de AGENTS.md: no correr como root sin necesidad. Hallazgo B de la auditoría de defaults, adelantado a petición del usuario sin esperar a la reorganización del almacenamiento.

## ⚙️ Contexto técnico

- El entrypoint de `grimmory/grimmory:v3.5.1` usa `USER_ID`/`GROUP_ID` con default 1000 y hace `su-exec`; solo chownea el primer nivel de `/app/data`, `/bookdrop`, `/books`.
- Host: `/cold-data/grimmory/{data,books,bookdrop}` (470 ficheros, 1,1 GB) es `root:root`. Samba no comparte esas rutas; sin cron ni servicios del host que las usen.
- Pasos: `chown -R 1000:1000 /cold-data/grimmory` en el host (la propiedad vive fuera de git) y quitar `USER_ID`/`GROUP_ID` de `lib/media/grimmory/grimmory.libsonnet`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `/cold-data/grimmory` y su contenido son de 1000:1000
- [x] #2 grimmory corre como uid/gid 1000 sin `USER_ID`/`GROUP_ID` en el repo
- [x] #3 grimmory arranca, la web y `/api/v1/healthcheck` responden y no hay errores de permisos en Loki
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `chown -R 1000:1000 /cold-data/grimmory` en el host con el pod aún como root (no le afecta).
2. Quitar `USER_ID`/`GROUP_ID` del `configEnv` y desplegar.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Host (fuera de git): `/cold-data/grimmory` es un subvolumen btrfs con snapper. El `chown -R` falló, como era de esperar, en `.snapshots/*` (solo lectura) y cambió el dueño del propio directorio `.snapshots`: se devolvió a `root:root` (snapper lo exige) y `snapper -c grimmory list` sigue funcionando. Todo lo vivo (`data`, `books`, `bookdrop`) queda 1000:1000; 0 ficheros con otro dueño fuera de `.snapshots`.
- Ojo: los snapshots antiguos conservan `root:root`. Si se restaura algo desde un snapshot, hay que volver a hacer `chown 1000:1000` de lo restaurado. Si se reinstala el NAS o se recrea el directorio, rehacer el `chown`.
- #440 (`c6d4141`): sin `USER_ID`/`GROUP_ID`; el entrypoint usa su default 1000:1000 y hace `su-exec`.
- Verificado: java corre como `booklore` (uid 1000), `/app/data`, `/books`, `/bookdrop` son 1000:1000 dentro del pod, la web responde 200, `/api/v1/healthcheck` da `UP` y Loki no muestra errores de permisos desde el arranque.
<!-- SECTION:NOTES:END -->
