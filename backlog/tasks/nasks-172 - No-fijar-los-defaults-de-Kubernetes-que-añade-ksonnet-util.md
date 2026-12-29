---
id: NASKS-172
title: No fijar los defaults de Kubernetes que añade ksonnet-util
status: Done
assignee: []
created_date: 2026-12-14 23:00
labels:
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

ksonnet-util añade a cada workload campos que heredamos sin decidirlos (`minReadySeconds: 10`, `revisionHistoryLimit: 10`, `updateStrategy: RollingUpdate`, `imagePullPolicy: IfNotPresent`). Se quitan en un único sitio, `core.labelApp`, para los recursos propios (no los de Helm).

## 🎯 Contexto funcional

Todo es el default de Kubernetes salvo `minReadySeconds`, que pasa de 10 a 0: un pod cuenta como disponible en cuanto está Ready. Al desplegar, rollout general de todos los workloads propios.

## ⚙️ Contexto técnico

- `deployment.new`: `minReadySeconds`, `revisionHistoryLimit`. `daemonSet.new`: `minReadySeconds`, `updateStrategy`. `statefulSet.new`: `updateStrategy`. `container.new`: `imagePullPolicy`.
- `updateStrategy` solo se quita si es exactamente `{ type: 'RollingUpdate' }`.
- No se tocan labels ni selectores (el label `name` es el selector y es inmutable).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `core.labelApp` quita los cuatro campos en workloads, Jobs y CronJobs propios
- [x] #2 El diff de `tk export` solo elimina esas claves; los recursos de Helm quedan idénticos
- [x] #3 Tras el rollout general, todos los workloads quedan sanos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Función `withoutInheritedDefaults` en `core.libsonnet`, aplicada en `labelApp` tras etiquetar cada recurso.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #498 (`13d7c14`).

- `minReadySeconds` se quita sin excepción (pasa a 0): una réplica y probes reales, Ready basta.
- `std.objectRemoveKey` revienta go-jsonnet 0.21 con objetos extendidos ("interface conversion… extendedObject"); se usa una comprensión de objeto.
- Diff de `tk export`: solo desaparecen 83 `imagePullPolicy`, 48 `minReadySeconds`, 43 `revisionHistoryLimit` y 11 `updateStrategy` (43 Deployments, 5 DaemonSets, 6 StatefulSets, 16 Jobs, 5 CronJobs); ninguna línea añadida; los 97 ficheros de Helm idénticos.
- En el clúster: los 68 workloads completaron el rollout, los 16 Jobs recreados terminaron bien y las apps responden. El agente de CrowdSec reinició otra vez mientras Loki rotaba y se recuperó solo.
<!-- SECTION:NOTES:END -->
