---
id: NASKS-205
title: 'Código sin comentarios por defecto: regla y limpieza'
status: Done
assignee: []
created_date: '2027-01-01T14:15:27Z'
updated_date: '2027-01-01T14:31:06Z'
field_updated_at:
  status: '2027-01-01T14:31:06.905Z'
  content: '2027-01-01T14:18:25.192Z'
labels:
  - docs
  - refactor
dependencies: []
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/657
priority: medium
ordinal: 94000
workflow_history:
  - at: '2027-01-01T14:15:27Z'
    status: To Do
  - at: '2027-01-01T14:15:37Z'
    from: To Do
    status: In Progress
  - at: '2027-01-01T14:16:05Z'
    checked: {ac: [1, 2, 3]}
  - at: '2027-01-01T14:18:25Z'
    checked: {ac: [4, 5, 6]}
  - at: '2027-01-01T14:31:06Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Dejar el código sin comentarios por defecto, guardar los porqués en los commits y limpiar los comentarios de Kotlin que ya existen.

## 🎯 Contexto funcional

Los comentarios ensucian el código y envejecen mal. La historia y las decisiones se entienden mejor en git, siempre que los commits las expliquen. Solo merece un comentario lo que parece un error y no lo es, o lo que se rompería si alguien lo «limpia»: ahí el aviso tiene que verse al ir a cambiarlo.

El caso que lo motivó fue la caída de CrowdSec tras un reinicio (PR #657): los commits que la causaron (#628 y #629) no explicaban por qué el LAPI necesitaba `DAC_OVERRIDE`.

## ⚙️ Contexto técnico

Dos PR:

1. La regla en `AGENTS.md`, la skill `/deploy` para que el squash conserve la explicación, y quitar el parámetro `because` de `RunAsRoot` y `WritableRootFilesystem`, que solo documenta (9 usos).
2. La limpieza de los comentarios de Kotlin (unos 650, más de 1.100 líneas). Los motivos que no estén ya en git van en el commit.

Fuera de alcance: los comentarios de los scripts, porque muchos se publican en ConfigMaps y tocarlos reinicia apps, y los `# renovate:` del CI, que tienen función.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 AGENTS.md recoge la regla de comentarios y ya no pide declarar los motivos en el código
- [x] #2 RunAsRoot y WritableRootFilesystem no tienen el parámetro because
- [x] #3 La skill deploy conserva la explicación en el commit del squash
- [x] #4 En Kotlin solo quedan comentarios que avisan de algo que parece un error o que se rompería al limpiarlo
- [x] #5 Los motivos eliminados que no estaban en git quedan en el mensaje del commit
- [x] #6 Los manifiestos generados son idénticos antes y después
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. PR 1: regla en AGENTS.md, squash con explicación en /deploy y quitar because.
2. PR 2: limpiar los comentarios de Kotlin, paquete a paquete, comprobando que los manifiestos no cambian.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR 1: regla en AGENTS.md, /deploy escribe el cuerpo del squash y because eliminado; los 9 motivos están en el commit.

PR 2: 568 de 659 comentarios de Kotlin eliminados; los motivos relevantes están en el commit. Manifiestos idénticos.
<!-- SECTION:NOTES:END -->
