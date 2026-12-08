---
title: "Correr grimmory como uid 1000 en vez de root"
status: In Progress
priority: 2
labels: [grimmory, security]
parent:
dependencies: []
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 18:20
---

## Description

## 📌 TLDR

grimmory corre como root (`USER_ID/GROUP_ID: 0`). Pasa al uid/gid por defecto de la imagen (1000) y se cambia el dueño de sus datos en el host.

## 🎯 Contexto funcional

Regla `runAsUser` de AGENTS.md: no correr como root sin necesidad. Hallazgo B de la auditoría de defaults, adelantado a petición del usuario sin esperar a la reorganización del almacenamiento.

## ⚙️ Contexto técnico

- El entrypoint de `grimmory/grimmory:v3.5.1` usa `USER_ID`/`GROUP_ID` con default 1000 y hace `su-exec`; solo chownea el primer nivel de `/app/data`, `/bookdrop`, `/books`.
- Host: `/cold-data/grimmory/{data,books,bookdrop}` (470 ficheros, 1,1 GB) es `root:root`. Samba no comparte esas rutas; sin cron ni servicios del host que las usen.
- Pasos: `chown -R 1000:1000 /cold-data/grimmory` en el host (la propiedad vive fuera de git) y quitar `USER_ID`/`GROUP_ID` de `lib/media/grimmory/grimmory.libsonnet`.

## Acceptance Criteria

- [ ] #1 `/cold-data/grimmory` y su contenido son de 1000:1000
- [ ] #2 grimmory corre como uid/gid 1000 sin `USER_ID`/`GROUP_ID` en el repo
- [ ] #3 grimmory arranca, la web y `/api/v1/healthcheck` responden y no hay errores de permisos en Loki

## Implementation Plan

## Implementation Notes
