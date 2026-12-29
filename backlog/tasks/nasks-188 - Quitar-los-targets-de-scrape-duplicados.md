---
id: NASKS-188
title: Quitar los targets de scrape duplicados
status: Done
assignee: []
created_date: '2026-12-22'
labels:
  - monitoring
  - victoriametrics
dependencies: []
references:
  - NASKS-189
  - https://docs.victoriametrics.com/victoriametrics/vmagent/#troubleshooting
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

VictoriaMetrics registra 11 errores «skipping duplicate scrape target» cada 30 segundos, de 8 pods con varios puertos.

## 🎯 Contexto funcional

No se pierden ni se duplican métricas, pero son unos 32.000 errores al día en Loki que ensucian los logs y el panel «Error Logs».

## ⚙️ Contexto técnico

- Kubernetes descubre un target por puerto declarado y `annotatedPort` reescribía el puerto de todos al de `prometheus.io/port`, así que acababan idénticos.
- Ahora se conserva solo el target cuyo puerto coincide con la anotación, con la acción `keep_if_equal` que recomienda la documentación de VictoriaMetrics.
- Con esa regla, un puerto anotado pero no declarado deja de scrapearse. Authelia (9959) y Alloy (12345) estaban en ese caso, así que pasan a declararlo.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 No aparecen más errores «skipping duplicate scrape target» en Loki
- [x] #2 Se scrapean los mismos targets que antes, incluidos Authelia y Alloy
- [x] #3 El diff de manifiestos solo afecta a `victoriametrics`, `authelia` y `alloy`
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Sustituir la reescritura de `__address__` por `keep_if_equal`.
2. Declarar los puertos de métricas de Authelia y Alloy.
3. Comprobar que todo puerto anotado está declarado, desplegar y comparar los targets.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **Cambio (PR #557)**: `annotatedPort` descarta con `keep_if_equal` los puertos que no coinciden con la anotación `prometheus.io/port`, en lugar de reescribir `__address__`. Por eso el puerto de métricas tiene que estar declarado en el contenedor: se declararon el 9959 de Authelia y el 12345 de Alloy.
- **Errores**: de 22 por minuto a ninguno en las 8 horas de logs revisadas el 22-12-2026, con un reinicio del NAS incluido.
- **Targets**: los mismos que antes, 4 en `kubernetes-pods` y 21 en `kubernetes-service-endpoints`, con Authelia y Alloy en `up`. Solo está caído `minecraft-exporter`, que ya lo estaba.
<!-- SECTION:NOTES:END -->
