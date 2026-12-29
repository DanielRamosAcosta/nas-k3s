---
id: NASKS-196
title: Pasar a Recreate las apps que no admiten dos instancias
status: Done
assignee: []
created_date: 2026-12-24 13:22
labels:
  - infra
dependencies: []
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/576
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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

`strategy = DeploymentStrategy.RECREATE` en cada Deployment. Deshace para estas apps lo que se hizo en NASKS-49 (Migrar StatefulSets a Deployments para zero-downtime rolling updates). Sigue a NASKS-195 (Deluge - pasar a Recreate para no duplicar instancias).

Argo CD rechaza el cambio (`spec.strategy.rollingUpdate: Forbidden`) hasta aplicar un patch puntual a cada Deployment.

Se quedan en `RollingUpdate`: Traefik, Authelia, Grafana y los exporters (interesa evitar el corte), y Radarr, Sonarr, Lidarr, Prowlarr, Bazarr, Seerr, Cleanuparr, Grimmory y FacturaScripts (riesgo menor: sin SQLite local en uso).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los nueve Deployments usan `Recreate` en el clúster
- [x] #2 Las ocho apps están `Synced` y `Healthy` en Argo CD
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado el 24-12-2026 en la PR #577. En los manifiestos solo cambia la estrategia.
- Argo CD rechazó los nueve cambios y se aplicó a cada Deployment el patch puntual: `kubectl patch deployment <nombre> -n <namespace> --type=merge -p '{"spec":{"strategy":{"type":"Recreate","rollingUpdate":null}}}'`. Después sincronizó solo.
- Ningún pod se reinició con el cambio: el relevo sin solape se verá en la próxima actualización de cada app.
- Se descartó un valor por defecto para todas las apps: hoy tendría demasiadas excepciones.
<!-- SECTION:NOTES:END -->
