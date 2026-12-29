---
id: NASKS-43
title: Migrar a cdk8s
status: Done
assignee: []
created_date: '2026-03-22T00:47:00Z'
updated_date: '2026-12-29T23:28:48Z'
field_updated_at:
  status: '2026-12-29T23:28:48.844Z'
  content: '2026-12-29T23:28:48.844Z'
labels: []
dependencies: []
references:
  - https://github.com/cdk8s-team/cdk8s/issues/2992
priority: low
ordinal: 52000
workflow_history:
  - at: '2026-12-29T23:28:48Z'
    from: Blocked
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Migrar la infraestructura del cluster de Jsonnet + Tanka a **cdk8s con TypeScript**. Planificar la migración progresiva de los módulos existentes en `lib/`.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Bloqueada por https://github.com/cdk8s-team/cdk8s/issues/2992
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
No se migró a cdk8s: la salida de Jsonnet + Tanka se hizo con un DSL propio de Kotlin sobre los modelos de fabric8 (#503, 2026-12-14). La tarea queda resuelta por esa vía y ya no depende de la issue de cdk8s.
<!-- SECTION:FINAL_SUMMARY:END -->
