---
id: NASKS-215
title: No compilar el repo en las PRs que solo tocan backlog
status: Done
assignee: []
created_date: '2027-01-02T03:03:34Z'
updated_date: '2027-01-02T03:12:49Z'
field_updated_at:
  status: '2027-01-02T03:12:49.662Z'
  content: '2027-01-02T03:12:49.662Z'
labels:
  - ci
dependencies: []
priority: medium
ordinal: 104000
workflow_history:
  - at: '2027-01-02T03:03:34Z'
    status: To Do
  - at: '2027-01-02T03:03:45Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T03:12:49Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR
Que una PR que solo toca `backlog/` o la documentación no compile el repo.

## 🎯 Contexto funcional
Cerrar una tarea obliga hoy a esperar unos 4 minutos de CI, aunque no cambie nada de lo que se despliega.

## ⚙️ Contexto técnico
Un trabajo previo mira los ficheros de la PR y, si todos son de `backlog/` o Markdown de la raíz, se saltan `Manifests`, `Kotlin` y `Analyze (java-kotlin)`. Un trabajo saltado con `if` cuenta como aprobado en los checks obligatorios; con `paths-ignore` se quedaría pendiente. En `main` se ejecuta siempre todo: un push de backlog puede sustituir en la cola a uno de código, que se quedaría sin desplegar.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Una PR que solo toca backlog o documentación no compila y se puede fusionar
- [x] #2 La detección de secretos corre en todas las PRs
- [x] #3 Una PR con cualquier otro fichero ejecuta todos los checks
- [x] #4 En main se ejecuta siempre todo
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Hecho en la PR #703, que ejecutó todos los checks por tocar los workflows. La #702, que solo toca backlog, se saltó la compilación: 45 s en vez de unos 4 minutos.
<!-- SECTION:NOTES:END -->
