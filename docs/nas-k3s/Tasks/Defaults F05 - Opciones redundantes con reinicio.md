---
title: "Defaults F05 - Opciones redundantes con reinicio"
status: To Do
priority: 3
labels: [defaults]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F04 - Modos debug en producción]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 5
---

## Description

## 📌 TLDR

Quitar el resto de opciones A (iguales al default) en tandas por dominio, con despliegue y prueba entre cada tanda.

## 🎯 Contexto funcional

Limpieza principal de la auditoría: cambian los manifiestos (reinician pods) pero no el comportamiento.

## ⚙️ Contexto técnico

Tandas (una PR + despliegue + prueba cada una):
1. Authelia: defaults de los 11 clientes OIDC, plantillas `{{ env }}`, `disabled: false`. Prueba: login OIDC en un cliente de cada tipo (público/confidencial).
2. Media: beets (14 claves), Immich (+ `mlConfigEnv`), seerr, sftpgo (verificar 8080), Servarr/jdownloader/slskd. Prueba: import de beets, búsqueda en una *arr, subida a Immich.
3. Monitorización: grafana, loki, promtail, victoriametrics, node-exporter, blackbox. Prueba: todos los targets `up=1`, dashboards y logs llegan.
4. Comms + bases de datos: mautrix/synapse A, couchdb `max_http_request_size`, couchdb-exporter, mariadb-exporter, postgres CronJobs. Prueba: mensaje vía bridge, LiveSync, backups.
5. Negocio/juegos/red: wger (salvo `NUMBER_OF_PROXIES`), facturascripts, minecraft, squaremap, laliga-proxy (mantener `UPSTREAM` explícito), gluetun, norznab.

## Acceptance Criteria

- [ ] #1 Cada tanda desplegada y probada antes de la siguiente
- [ ] #2 Pruebas funcionales de cada tanda registradas en Implementation Notes
- [ ] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
