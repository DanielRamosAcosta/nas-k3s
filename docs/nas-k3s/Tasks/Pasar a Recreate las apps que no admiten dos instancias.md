---
title: "Pasar a Recreate las apps que no admiten dos instancias"
status: In Progress
priority: 2
labels:
  - infra
parent:
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/576
created_date: 2026-12-24 13:22
---

## Description

## 📌 TLDR

Nueve Deployments más, aparte de Deluge, no deberían tener dos instancias a la vez en los despliegues. Se pasan a `Recreate`.

## 🎯 Contexto funcional

Con `RollingUpdate` el pod nuevo arranca antes de que el viejo termine. En estas apps eso puede causar problemas (riesgo deducido, no fallos observados):

- **Jellyfin, Navidrome, Beets, slskd**: SQLite compartida; slskd, además, la misma sesión de Soulseek.
- **JDownloader**: los mismos ficheros de configuración.
- **Synapse, mautrix-whatsapp**: la misma base de datos y, en mautrix, la misma sesión de WhatsApp.
- **celery-beat de wger y de Securo**: tareas programadas lanzadas dos veces.

A cambio, cada una tiene un corte breve al actualizarse.

## ⚙️ Contexto técnico

`strategy = DeploymentStrategy.RECREATE` en cada Deployment. Deshace para estas apps lo que se hizo en [[Migrar StatefulSets a Deployments para zero-downtime rolling updates]]. Sigue a [[Deluge - pasar a Recreate para no duplicar instancias]].

Argo CD rechaza el cambio (`spec.strategy.rollingUpdate: Forbidden`) hasta aplicar un patch puntual a cada Deployment.

Se quedan en `RollingUpdate`: Traefik, Authelia, Grafana y los exporters (interesa evitar el corte), y Radarr, Sonarr, Lidarr, Prowlarr, Bazarr, Seerr, Cleanuparr, Grimmory y FacturaScripts (riesgo menor: sin SQLite local en uso).

## Acceptance Criteria

- [ ] #1 Los nueve Deployments usan `Recreate` en el clúster
- [ ] #2 Las ocho apps están `Synced` y `Healthy` en Argo CD

## Implementation Plan

## Implementation Notes

