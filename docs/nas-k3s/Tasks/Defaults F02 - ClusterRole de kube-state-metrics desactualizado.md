---
title: "Defaults F02 - ClusterRole de kube-state-metrics desactualizado"
status: To Do
priority: 2
labels: [monitoring, bug, rbac]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F01 - Valores Helm con render idéntico]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 2
---

## Description

## 📌 TLDR

Alinear el ClusterRole de kube-state-metrics con el de upstream v2.20.0.

## 🎯 Contexto funcional

Problema real 1: faltan permisos (`endpointslices`, `Mutating/ValidatingAdmissionPolicy` y bindings, `ingressclasses`), Loki muestra `forbidden` constantes y esas métricas no se recogen.

## ⚙️ Contexto técnico

- `lib/monitoring/kube-state-metrics/kube-state-metrics.libsonnet` frente a `examples/standard/cluster-role.yaml@v2.20.0`.

## Acceptance Criteria

- [ ] #1 ClusterRole alineado con upstream v2.20.0
- [ ] #2 Sin errores `Failed to watch … forbidden` en Loki tras el despliegue
- [ ] #3 Las métricas `kube_endpointslice_*` (y demás nuevas) aparecen en VictoriaMetrics
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
