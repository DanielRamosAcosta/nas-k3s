---
id: NASKS-110
title: Renombrar el contenedor de los Jobs postgres-create-user
status: Done
assignee: []
created_date: 2026-11-29 20:00
labels:
  - kotlin-migration-review
  - postgres
  - naming
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El contenedor de los 11 Jobs `postgres-create-user-<user>` pasa de llamarse `create-user` a `create-user-<user>`, que es el propósito del Job (igual que `create-monitoring-user`). No cambia el comportamiento.

## 🎯 Contexto funcional

En la migración a cdk8s el contenedor se llama, por convención, como el propósito del Job. Alinear `main` evita nombres explícitos en Kotlin.

## ⚙️ Contexto técnico

`spec.template` de un Job es inmutable: ArgoCD no puede parchear los Jobs existentes (confirmado con `kubectl apply --dry-run=server`). Decisión: después del merge se borran a mano los 11 Jobs, que ya están `Complete`, y ArgoCD los recrea con el spec nuevo. El script `postgres.create-user.sh` es idempotente.

Problema latente: la próxima subida de la imagen de Postgres (Renovate) cambiará también el `template` de estos Jobs y chocará igual.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los 11 Jobs tienen el contenedor `create-user-<user>`; no cambian ni el nombre del Job, ni el script, ni las variables de entorno
- [x] #2 Los 11 Jobs se recrean y terminan en `Complete`, y la Application `postgres` vuelve a `Synced`/`Healthy`
<!-- AC:END -->
