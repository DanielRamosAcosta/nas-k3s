---
id: NASKS-121
title: Unificar las probes de Sonarr y Lidarr con Host localhost
status: Done
assignee: []
created_date: 2026-12-06 22:50
labels:
  - arr
  - probes
dependencies: []
references:
  - '#365'
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Sonarr y Lidarr envían `Host: localhost` en sus probes `/ping`, como ya hacen Radarr y Prowlarr (#365).

## 🎯 Contexto funcional

Allowed Hosts (obligatorio en Radarr 7/Prowlarr 2.7 con la autenticación desactivada para direcciones locales) rechaza las sondas del kubelet, que llegan con la IP del pod. Sonarr y Lidarr comparten código con ellos, así que una actualización puede exigir lo mismo y dejarlos sin probes. Enviar la cabecera desde ya no tiene coste.

## ⚙️ Contexto técnico

`u.probes.http('/ping', <puerto>, host='localhost')` en `lib/arr/sonarr/sonarr.libsonnet` (8989) y `lib/arr/lidarr/lidarr.libsonnet` (8686).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las probes de Sonarr y Lidarr envían `Host: localhost`
- [x] #2 Ambos pods siguen Ready tras el despliegue
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en #399 (`ced0f26`). Readiness y liveness de `sonarr` (8989) y `lidarr` (8686) envían `Host: localhost`.
- Pods nuevos `sonarr-7f668d8c8-h9r6z` y `lidarr-58c5585757-ntxxz` Ready, 0 reinicios y sin eventos `Unhealthy` a los 2 minutos. Los `Unhealthy` que se ven en el namespace son de los pods anteriores (connection refused al terminar).
<!-- SECTION:NOTES:END -->
