---
id: NASKS-162
title: Backup automático PreSync en apps con BBDD
status: To Do
assignee: []
created_date: 2026-12-14 00:05
labels:
  - backup
  - reliability
  - argocd
  - postgres
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Hacer un dump de la BBDD de la app justo antes de cada sync de ArgoCD, para que un upgrade con migraciones siempre tenga marcha atrás.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: NASKS-163 (Renovate por tiers - servicios críticos sin automerge), NASKS-166 (Sondas sintéticas de blackbox sobre login y rutas críticas), NASKS-162 (Backup automático PreSync en apps con BBDD), NASKS-165 (Smoke test PostSync de login OIDC), NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)) y NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos).

Volver a la imagen anterior no deshace las migraciones de esquema: suele ser lo que impide revertir un upgrade (lo vimos en FacturaScripts e Immich). El backup lógico diario puede ser de horas antes; un dump justo antes del cambio garantiza un punto de restauración exacto.

## ⚙️ Contexto técnico

- Hook `argocd.argoproj.io/hook: PreSync` (Job) en cada app con BBDD, que ejecute `pg_dump` (o `mariadb-dump`) solo de su base.
- Reutilizar la imagen y el destino de los backups lógicos por BBDD que ya existen, con un prefijo o etiqueta propia (`pre-sync`).
- `hook-delete-policy` para no acumular Jobs, y retención acotada de los dumps pre-sync (p. ej. los últimos N por BBDD).
- Si el Job falla, el sync se para (comportamiento por defecto de los hooks).
- En el DSL de Kotlin, encaja como una pieza de `platform/` que añade el hook a cualquier app que declare una BBDD.
- Referencias: skills `postgres-create-backup` y `postgres-restore-backup`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Cada app con BBDD hace un dump de su base en un hook PreSync de ArgoCD
- [ ] #2 Si el backup falla, el sync no avanza
- [ ] #3 La retención de los dumps pre-sync está acotada y no llena el disco
- [ ] #4 Un restore desde un dump pre-sync está probado en al menos una app
<!-- AC:END -->
