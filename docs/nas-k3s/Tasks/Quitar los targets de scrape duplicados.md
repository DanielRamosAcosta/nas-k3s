---
title: "Quitar los targets de scrape duplicados"
status: In Progress
priority: 3
labels:
  - monitoring
  - victoriametrics
parent:
references:
  - "[[Arreglar el scrape de kube-state-metrics]]"
  - https://docs.victoriametrics.com/victoriametrics/vmagent/#troubleshooting
created_date: 2026-12-22
---

## Description

## 📌 TLDR

VictoriaMetrics registra 11 errores «skipping duplicate scrape target» cada 30 segundos, de 8 pods con varios puertos.

## 🎯 Contexto funcional

No se pierden ni se duplican métricas, pero son unos 32.000 errores al día en Loki que ensucian los logs y el panel «Error Logs».

## ⚙️ Contexto técnico

- Kubernetes descubre un target por puerto declarado y `annotatedPort` reescribía el puerto de todos al de `prometheus.io/port`, así que acababan idénticos.
- Ahora se conserva solo el target cuyo puerto coincide con la anotación, con la acción `keep_if_equal` que recomienda la documentación de VictoriaMetrics.
- Con esa regla, un puerto anotado pero no declarado deja de scrapearse. Authelia (9959) y Alloy (12345) estaban en ese caso, así que pasan a declararlo.

## Acceptance Criteria

- [ ] #1 No aparecen más errores «skipping duplicate scrape target» en Loki
- [ ] #2 Se scrapean los mismos targets que antes, incluidos Authelia y Alloy
- [x] #3 El diff de manifiestos solo afecta a `victoriametrics`, `authelia` y `alloy`

## Implementation Plan

1. Sustituir la reescritura de `__address__` por `keep_if_equal`.
2. Declarar los puertos de métricas de Authelia y Alloy.
3. Comprobar que todo puerto anotado está declarado, desplegar y comparar los targets.

## Implementation Notes

