---
title: "Defaults F10 - Versiones sin fijar"
status: To Do
priority: 3
labels: [versions]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F09 - mautrix-whatsapp como root y registration duplicado]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 10
---

## Description

## 📌 TLDR

Fijar la versión de tor-proxy y del plugin de Grafana, y renombrar `GF_INSTALL_PLUGINS`.

## 🎯 Contexto funcional

Problema real 9: tor-proxy usa `latest` y el plugin de VictoriaMetrics se instala sin versión; `GF_INSTALL_PLUGINS` está obsoleta en Grafana 13.

## ⚙️ Contexto técnico

- `lib/versions.json`, `lib/arr/tor-proxy/*`, `lib/monitoring/grafana/grafana.libsonnet` (`GF_PLUGINS_PREINSTALL_SYNC` con versión).
- Comprobar que Renovate los detecta.

## Acceptance Criteria

- [ ] #1 tor-proxy con versión fija y funcionando para norznab
- [ ] #2 Plugin de Grafana con versión fija vía `GF_PLUGINS_PREINSTALL_SYNC`
- [ ] #3 Datasource de VictoriaMetrics operativo tras el cambio
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
