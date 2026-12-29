---
id: NASKS-193
title: Espaciar el refresco de canales de Invidious
status: In Progress
assignee: []
created_date: 2026-12-22 20:54
labels:
  - media
  - bugfix
dependencies: []
references:
  - https://github.com/iv-org/invidious/issues/6074
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Subir `channel_refresh_interval` de Invidious de 30 minutos (el valor por defecto) a 2 horas, para dejar de provocar miles de errores cada madrugada.

## 🎯 Contexto funcional

Todos los días, durante unas horas, Invidious no puede refrescar las suscripciones y no aparecen vídeos nuevos. El log se llena de `RefreshChannelsJob: <canal> : Deleted or invalid channel` (8.861 líneas el 22-12-2026), aunque los canales existen.

Contrapartida del cambio: un vídeo nuevo puede tardar unas 2 horas en aparecer en las suscripciones.

## ⚙️ Contexto técnico

- `RefreshChannelsJob` pide el feed RSS de cada canal (unos 1.300) en cada pasada: unas 60.000 peticiones al día con el intervalo por defecto.
- Los fallos empiezan entre las 03:30 y las 06:00 UTC y acaban siempre hacia las 08:00 UTC, medianoche del Pacífico. Eso apunta a una cuota diaria de YouTube. Es una hipótesis: Invidious no registra el código HTTP.
- Con 2 horas, las peticiones bajan a una cuarta parte.
- Consulta para comprobarlo: `sum(count_over_time({namespace="media", container="invidious"} |= "Deleted or invalid channel" [1h]))`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Invidious refresca los canales cada 2 horas
- [ ] #2 Tras el despliegue, pasan 3 días seguidos sin el pico de errores de madrugada
- [ ] #3 Las suscripciones siguen recibiendo vídeos nuevos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Fijar `channelRefreshInterval = "2h"` en la configuración de Invidious.
2. Desplegar y revisar los errores durante 3 días. Si los picos siguen, la hipótesis de la cuota es falsa: revertir el intervalo y capturar la respuesta HTTP del RSS durante un pico.
<!-- SECTION:PLAN:END -->
