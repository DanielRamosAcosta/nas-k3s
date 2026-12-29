---
id: NASKS-200
title: Volver de Obsidian a Backlog.md 2.x para gestionar las tareas
status: Done
assignee: []
created_date: '2026-12-29T23:14:11Z'
updated_date: '2026-12-29T23:18:10Z'
field_updated_at:
  content: '2026-12-29T23:18:10.210Z'
  status: '2026-12-29T23:18:10.210Z'
labels:
  - tooling
  - dx
dependencies: []
references:
  - https://github.com/MrLesk/Backlog.md/blob/main/MIGRATING-TO-2.0.md
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/252
priority: high
type: chore
ordinal: 87000
workflow_history:
  - at: '2026-12-29T23:14:11Z'
    status: In Progress
  - at: '2026-12-29T23:15:03Z'
    checked: {ac: [1, 2, 3, 4, 5]}
  - at: '2026-12-29T23:18:10Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Las tareas y los documentos vuelven del vault de Obsidian a Backlog.md 2.x, y el vault se retira del repo.

## 🎯 Contexto funcional

El repo pasó de Backlog.md a Obsidian en #252, pero Obsidian no ha convencido. Backlog.md 2.x mejora mucho el CLI, que es ahora la vía para los agentes: la 2.0 eliminó el servidor MCP.

## ⚙️ Contexto técnico

No sirve revertir #252: el vault ha crecido de 115 a 220 tareas. Se convierte su contenido actual con un script de un solo uso, recuperando de git los IDs antiguos; las tareas sin ID se numeran desde NASKS-90 por fecha de creación. Las tareas pasan a editarse solo con el CLI.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las 220 tareas y los 10 documentos del vault están en Backlog sin perder texto ni enlaces
- [x] #2 Las tareas que tenían ID de Backlog antes de #252 lo recuperan
- [x] #3 backlog doctor no informa de problemas y una edición por CLI no altera el resto de la tarea
- [x] #4 AGENTS.md, las skills y el README describen el flujo con el CLI de Backlog
- [x] #5 El vault de Obsidian y el servidor MCP de Backlog ya no están en el repo
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Inicializar Backlog en una rama
2. Convertir el vault y verificar que no se pierde contenido
3. Adaptar AGENTS.md, las skills y el README, y retirar el vault y el MCP
4. Probar el flujo completo, abrir la PR y fusionar con el OK del usuario
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Convertidas las 220 tareas y los 10 documentos. Comparadas línea a línea origen y destino: 0 líneas perdidas y ningún enlace sin resolver.
- 110 tareas recuperan su ID original; 3 que eran borradores y las 107 nuevas van de NASKS-90 a NASKS-199.
- Las 2 tareas Archived están en `backlog/archive/tasks/`; su estado queda como To Do porque Backlog no tiene ese estado.
- Los wikilinks pasan a `NASKS-N (título)`.
- Incluye el commit de la PR #536, que añadía notas a una tarea del vault.
- Probado en una copia: crear, editar, cerrar (rechaza Done con criterios sin marcar) y archivar; la web carga las 218 tareas activas.
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Las tareas y documentos vuelven a Backlog.md 2.x sin perder contenido, los agentes trabajan con el CLI y el vault de Obsidian y el MCP de Backlog salen del repo.
<!-- SECTION:FINAL_SUMMARY:END -->
