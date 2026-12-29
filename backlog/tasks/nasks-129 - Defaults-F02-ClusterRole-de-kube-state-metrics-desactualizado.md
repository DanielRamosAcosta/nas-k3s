---
id: NASKS-129
title: Defaults F02 - ClusterRole de kube-state-metrics desactualizado
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - monitoring
  - bug
  - rbac
dependencies:
  - NASKS-128
references:
  - doc-8
parent_task_id: NASKS-127
priority: medium
ordinal: 2
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Alinear el ClusterRole de kube-state-metrics con el de upstream v2.20.0.

## 🎯 Contexto funcional

Problema real 1: faltan permisos (`endpointslices`, `Mutating/ValidatingAdmissionPolicy` y bindings, `ingressclasses`), Loki muestra `forbidden` constantes y esas métricas no se recogen.

## ⚙️ Contexto técnico

- `lib/monitoring/kube-state-metrics/kube-state-metrics.libsonnet` frente a `examples/standard/cluster-role.yaml@v2.20.0`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 ClusterRole alineado con upstream v2.20.0
- [x] #2 Sin errores `Failed to watch … forbidden` en Loki tras el despliegue
- [x] #3 Las métricas `kube_endpointslice_*` (y demás nuevas) aparecen en VictoriaMetrics
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Comparar las reglas de `kube-state-metrics.libsonnet` con `examples/standard/cluster-role.yaml@v2.20.0` y añadir las que faltan, siguiendo el estilo del fichero.
2. Baseline en Loki de `Failed to watch|forbidden` (10 min), desplegar y repetir la consulta tras aplicar el ClusterRole.
3. Comprobar en VictoriaMetrics las series nuevas y que el target sigue a `up=1`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #411 → `5bf50f4` `fix(kube-state-metrics): align the ClusterRole with upstream v2.20.0`. Añade `discovery.k8s.io/endpointslices`, `admissionregistration.k8s.io/{mutating,validating}admissionpolicies(+bindings)` y `networking.k8s.io/ingressclasses`. El diff de `tk export` solo toca `ClusterRole-kube-state-metrics` (las reglas quedan iguales que las de upstream, en otro orden).
- Sin reinicio: el RBAC no cambia el pod y KSM reintenta los watches solo. ArgoCD `Synced/Healthy`, pod sin reinicios.
- Loki (`{namespace="monitoring", container="kube-state-metrics"} |~ "Failed to watch|forbidden"`): baseline 156 líneas en 10 min, todas `forbidden` (EndpointSlice, Validating/MutatingAdmissionPolicy(+Binding)…). Tras aplicar el ClusterRole (14:11:53Z) hay **0 `forbidden`**.
- Residual (no es de permisos): k3s v1.34.5 solo sirve `admissionregistration.k8s.io/v1` sin `MutatingAdmissionPolicy`/`Binding` (GA en Kubernetes 1.36), así que KSM sigue logueando `Failed to watch … the server could not find the requested resource` para esos dos tipos (~6 líneas/min). No hay flag para excluir recursos, solo `--resources` con la lista completa (30 tipos), que contradice el objetivo de la auditoría; se deja así y se irá solo al subir el clúster a 1.36.
- VictoriaMetrics: aparecen `kube_endpointslice_{info,created,endpoints,ports}` (61 slices). No hay series de `validatingadmissionpolicy*` porque no existen objetos de ese tipo, ni de `ingressclass` porque `ingressclasses` no está en los `--resources` por defecto de v2.20.0 (el permiso se añade solo para alinear con upstream). `up{job="kubernetes-service-endpoints", app="kube-state-metrics"} = 1`.
<!-- SECTION:NOTES:END -->
