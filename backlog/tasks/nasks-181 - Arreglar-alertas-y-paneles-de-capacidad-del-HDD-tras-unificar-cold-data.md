---
id: NASKS-181
title: Arreglar alertas y paneles de capacidad del HDD tras unificar cold-data
status: Done
assignee: []
created_date: 2026-12-20 16:54
labels:
  - monitoring
  - storage
dependencies: []
parent_task_id: NASKS-116
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Tras la fase 1 de la reorganización del almacenamiento, el HDD ya no se monta como subvolúmenes `/cold-data/<x>` sino como un único `/cold-data`. Las alertas y paneles de capacidad que filtraban por los mountpoints antiguos se quedaron sin datos.

## 🎯 Contexto funcional

La alerta **HDD BTRFS Space Low** lleva en `NoData` desde el 19-12 19:26 UTC: si el HDD se llenara, no avisaría. Los paneles de uso del HDD en los dashboards **Main** y **NAS Vanity** salen vacíos, y el panel «💰 Ahorrado desde el inicio» calcula de menos porque solo suma el SSD.

## ⚙️ Contexto técnico

Las métricas están bien: node-exporter expone `node_filesystem_*{device="/dev/sda", mountpoint="/cold-data"}` desde el 19-12 ~18:25 UTC. Lo roto son los filtros de las consultas:

- Alerta `efgerzys0yewwd` (HDD BTRFS Space Low): `mountpoint=~"/cold-data/.*"`.
- Dashboard `da4564c` (Main): Storage (HDD, HDD Size), Cold Data Usage y 💰 Ahorrado → `mountpoint="/cold-data/immich"`.
- Dashboard `vanity` (NAS Vanity): 💾 Media almacenada y 💽 HDD usado → `mountpoint="/cold-data/immich"`.

Las alertas y estos dashboards se gestionan desde la interfaz de Grafana, no desde el repo, así que el golden master no podía detectar el cambio.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 La alerta HDD BTRFS Space Low evalúa con datos (`health: ok`) filtrando por `mountpoint="/cold-data"`
- [x] #2 Los paneles de HDD de Main y NAS Vanity vuelven a mostrar datos
- [x] #3 Las alertas SSD Space Low y HDD BTRFS Space Low pasan a `Alerting` si se quedan sin datos
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Cambios hechos el 20-12 directamente en Grafana (no viven en el repo):

- **HDD BTRFS Space Low** (`efgerzys0yewwd`): `mountpoint=~"/cold-data/.*"` → `mountpoint="/cold-data"`; `noDataState: NoData` → `Alerting`. Tras el cambio, `health: ok` (el HDD está al ~34,5 %).
- **SSD Space Low** (`ffgerzt22tslca`): solo `noDataState: NoData` → `Alerting`.
- **Main** (`da4564c`, v60): elementos `panel-19` (Storage, incluida la transformación que mapea la serie por el texto de la query), `panel-73` (Cold Data Usage) y `panel-200` (💰 Ahorrado) pasan a `/cold-data`.
- **NAS Vanity** (`vanity`, v8): 💾 Media almacenada y 💽 HDD usado pasan a `/cold-data`.

El dashboard Main se lee como v1 desde `/api/dashboards`, pero la herramienta de patch lo trata como v2 (`elements.panel-N`): hay que usar esas rutas.
<!-- SECTION:NOTES:END -->
