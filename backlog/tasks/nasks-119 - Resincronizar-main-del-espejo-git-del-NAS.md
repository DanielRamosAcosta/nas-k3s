---
id: NASKS-119
title: Resincronizar main del espejo git del NAS
status: Done
assignee: []
created_date: 2026-12-06 21:40
labels:
  - git
  - nas
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

`origin` empuja a GitHub y al espejo `nas:/cold-data/git/dani/infra/nas-k3s.git`. La `main` del espejo está parada en `dc5fa0e` (commit directo que nunca llegó a GitHub) y rechaza todo push a `main` por non-fast-forward.

## 🎯 Contexto funcional

Cada `git push` a `origin` en `main` falla en el espejo y el espejo deja de ser una copia fiel de GitHub.

## ⚙️ Contexto técnico

Todo el contenido de `dc5fa0e` ya está en GitHub: las dos notas de tareas son idénticas en `origin/main` y la línea `TORRENTCLAW_APIKEY.txt` de `.gitignore` entró en #368. Basta con mover `main` del espejo a la `main` de GitHub con `--force-with-lease` contra `dc5fa0e`. Las demás ramas del espejo no están afectadas.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `main` del espejo coincide con `main` de GitHub
- [x] #2 No se pierde contenido: todo lo de `dc5fa0e` está en GitHub
- [x] #3 Queda identificada la causa del desfase y una propuesta para que no vuelva a pasar
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- `git push nas --force-with-lease=main:dc5fa0e origin/main:refs/heads/main` → `dc5fa0e...0c80d6a (forced update)`. Espejo y GitHub en `0c80d6a`.
- Sin pérdida: las dos notas de `dc5fa0e` son idénticas en `origin/main` y la línea `TORRENTCLAW_APIKEY.txt` de `.gitignore` entró en #368.
- Causa: `dc5fa0e` se empujó directamente al espejo y nunca llegó a GitHub; desde ahí `main` del espejo dejó de avanzar (non-fast-forward).
- Causa de fondo: los merges ocurren en GitHub y `main` está protegida (push directo rechazado por las reglas del repo), así que `main` del espejo solo avanza si alguien la empuja a mano → seguirá quedándose atrás tras cada merge. Opciones: un paso en `/deploy` tras el merge o un fetch periódico en el NAS. Decisión del usuario: no automatizarlo; el espejo puede quedarse atrás (ya no divergido, un push normal lo pone al día).
<!-- SECTION:NOTES:END -->
