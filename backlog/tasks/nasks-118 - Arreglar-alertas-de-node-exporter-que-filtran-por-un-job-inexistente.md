---
id: NASKS-118
title: Arreglar alertas de node-exporter que filtran por un job inexistente
status: Done
assignee: []
created_date: 2026-12-06 21:40
labels:
  - monitoring
  - alerting
  - grafana
dependencies: []
references:
  - NASKS-117
  - NASKS-1
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Las 8 alertas de disco y temperatura (SSD/HDD/CPU/NVMe/RAM) filtran por `job="node-exporter"`, un job que no existe → nunca saltan. Hay que filtrar por una etiqueta que sí exista.

## 🎯 Contexto funcional

Son alertas críticas de hardware (espacio en disco, temperatura). Hoy sus consultas no devuelven series, así que un disco lleno o una CPU sobrecalentada no avisarían.

## ⚙️ Contexto técnico

node-exporter se recoge con el job `kubernetes-service-endpoints` (scrape por anotación del Service); `job` nunca vale `node-exporter`. Las etiquetas del Service se mapean a la serie: `name="node-exporter"` es la misma que ya usa el dashboard Main (`up{name="node-exporter"}`). Las reglas viven en la BD de Grafana (carpeta `nas-alerts`, sin provenance), no en git → se editan vía la API de provisioning.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Ninguna regla de alerta filtra por `job="node-exporter"`
- [x] #2 La consulta de cada una de las 8 reglas devuelve series en VictoriaMetrics
- [x] #3 Las 8 reglas evalúan con `health: ok` tras el cambio
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Editadas vía `PUT /api/v1/provisioning/alert-rules/<uid>` con `X-Disable-Provenance: true` (siguen editables desde la UI; provenance sigue vacío). Solo cambia la expresión de la consulta A; umbrales, `for`, etiquetas y anotaciones intactos.
- Temperaturas (CPU, NVMe, RAM × warning/critical): `job="node-exporter"` → `name="node-exporter"` (etiqueta del Service, la misma del dashboard Main).
- Espacio: además del job, el filtro por dispositivo estaba roto: el HDD ya no es `/dev/sdb` sino `/dev/sda` (las letras cambian entre reinicios). Pasan a filtrar por punto de montaje:
  - SSD: `mountpoint="/"` (sale como `/dev/nvme1n1p2`, 18 % usado).
  - HDD: `fstype="btrfs", mountpoint=~"/cold-data/.*"` (sale como `/dev/sda`, 37 % usado).
  - Se mantiene `max by (device)` para que `{{ $labels.device }}` siga en las anotaciones.
- Verificado: ninguna regla contiene `job="node-exporter"`; las 8 evalúan con `health: ok` y con instancias en `normal` (antes, 0 instancias).
- Por qué fallaban en silencio: `noDataState: OK` → una consulta sin series se trataba como «todo bien». Con el OK del usuario, las 8 pasan a `noDataState: NoData`: si una consulta vuelve a quedarse sin series, la regla avisa.
<!-- SECTION:NOTES:END -->
