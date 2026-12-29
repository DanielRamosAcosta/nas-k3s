---
id: NASKS-137
title: Defaults F10 - Versiones sin fijar
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - versions
dependencies:
  - NASKS-136
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 10
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Fijar la versión de tor-proxy y del plugin de Grafana, y renombrar `GF_INSTALL_PLUGINS`.

## 🎯 Contexto funcional

Problema real 9: tor-proxy usa `latest` y el plugin de VictoriaMetrics se instala sin versión; `GF_INSTALL_PLUGINS` está obsoleta en Grafana 13.

## ⚙️ Contexto técnico

- `lib/versions.json`, `lib/arr/tor-proxy/*`, `lib/monitoring/grafana/grafana.libsonnet` (`GF_PLUGINS_PREINSTALL_SYNC` con versión).
- Comprobar que Renovate los detecta.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 tor-proxy con versión fija y funcionando para norznab
- [x] #2 Plugin de Grafana con versión fija vía `GF_PLUGINS_PREINSTALL_SYNC`
- [x] #3 Datasource de VictoriaMetrics operativo tras el cambio
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Sacar la versión real de tor-proxy (digest del pod en ejecución) y fijarla en `versions.json`.
2. Sustituir `GF_INSTALL_PLUGINS` por `GF_PLUGINS_PREINSTALL_SYNC` con la versión instalada del plugin.
3. Desplegar en el lote de sistema (PR #418) y probar norznab vía Tor y el DS de VictoriaMetrics.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #418 → `b0bdaa1`.
- tor-proxy: el pod corría `latest` con digest `sha256:6eac518e…`, que coincide exactamente con el índice del tag `0.4.9.8` (Tor 0.4.9.8); se fijó `0.4.9.8` (upstream publica tags versionados, no hace falta digest). Renovate lo detectó en minutos y auto-mergeó la subida a `0.4.9.18` (PR #419 → `6973704`), que es la que corre ahora.
- grafana: `GF_PLUGINS_PREINSTALL_SYNC: victoriametrics-metrics-datasource@1.0.3` (la versión instalada, leída de su `plugin.json`). Tras el reinicio sigue instalada la 1.0.3. Ojo: Renovate no vigila esta versión (su regex solo cubre las imágenes de `versions.json`); queda como pin manual.
- Pruebas: `curl -x http://tor-proxy.arr.svc.cluster.local:8118 https://check.torproject.org/api/ip` → `IsTor: true` y DonTorrent responde 301 a través de Tor; norznab responde a `t=caps` y `t=search`. `query_prometheus` sobre `P4169E866C3094E38` responde (`count(up == 1)` = 32). Pods Ready y sin errores nuevos en Loki.
<!-- SECTION:NOTES:END -->
