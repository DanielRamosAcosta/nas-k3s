---
id: NASKS-189
title: Arreglar el scrape de kube-state-metrics
status: Done
assignee: []
created_date: 2026-12-22 00:15
labels:
  - monitoring
  - victoriametrics
dependencies: []
references:
  - NASKS-150
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

VictoriaMetrics no recibe ninguna métrica `kube_*` desde el 14-12-2026 a las 21:17 UTC: el job `kube-state-metrics` filtra por un nombre de puerto que ya no existe.

## 🎯 Contexto funcional

Sin estas métricas fallan los 8 paneles de estado de Kubernetes del dashboard Main y «Pods activos» de NAS Vanity. Cuatro de los de Main usan `OR vector(0)`, así que muestran un 0 falso en vez de «No data». La alerta «Pod Not Ready» queda ciega, porque trata la falta de datos como OK.

## ⚙️ Contexto técnico

- La PR #495 renombró el puerto del Service de `kube-state-metrics-metrics` a `metrics`; el `keep` del job en `ScrapeConfig.kt` siguió esperando el nombre antiguo y descarta el target.
- El arreglo es ajustar ese regex. Los dashboards no cambian.
- El hueco de datos hasta el despliegue no se recupera.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `up{job="kube-state-metrics"} == 1` en VictoriaMetrics
- [x] #2 Los paneles de Kubernetes de Main y «Pods activos» de NAS Vanity muestran datos reales
- [x] #3 El diff de manifiestos solo afecta a `victoriametrics`
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Cambiar el regex del job `kube-state-metrics` para que espere el puerto `metrics`.
2. Comprobar el diff con `scripts/golden-master.sh`.
3. Tras el despliegue, verificar el target y los paneles.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #555 (`1a31559`): el regex del job pasa a `kube-state-metrics;metrics`. Solo cambió el ConfigMap de `victoriametrics`; Reloader reinició el pod.
- Verificado el 22-12-2026: `up == 1`, 69 pods en ejecución, 0 no listos y 0 de 55 deployments incompletos. Los paneles se comprobaron por sus métricas y consultas, no visualmente.
- Sin datos `kube_*` entre el 14-12-2026 21:17 UTC y el 22-12-2026 00:27 UTC.
- Pendiente, fuera de alcance: la alerta «Pod Not Ready» no mira los init containers y trata la falta de datos como OK.
<!-- SECTION:NOTES:END -->
