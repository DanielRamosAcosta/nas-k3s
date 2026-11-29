---
title: "Alinear immich y los Jobs create-user de mariadb"
status: In Progress
priority: 3
labels:
  - kotlin-migration-review
  - naming
parent:
references: []
created_date: 2026-11-30 00:35
---

## Description

## 📌 TLDR

Alineaciones sin efecto funcional para la migración a cdk8s:
- **mariadb:** contenedor de los Jobs `mariadb-create-user-<user>` → `create-user-<user>`.
- **immich:**
  - declarar el puerto `metrics` (8081) en el contenedor `immich`;
  - renombrar el emptyDir `merged-config` → `config`;
  - ordenar `volumes` como sus montajes (`upload`, `config`, `config-json`).

## 🎯 Contexto funcional

El DSL de Kotlin deriva estos nombres por convención. Alinear `main` evita nombres explícitos en Kotlin.

## ⚙️ Contexto técnico

- **mariadb:** `mariadb-create-user-grimmory` no es hook de ArgoCD y `spec.template` es inmutable, así que la sincronización fallará igual que en Postgres (#379).
- **immich:** el Service gana el puerto `immich-metrics` (8081), y las anotaciones de Prometheus no cambian.
- **Hallazgo previo, no causado por esta tarea:** desde la subida a immich v3.4.2 (#349, 2026-11-18), `:8081`/`:8082` responden `400 Bad Request` en cualquier ruta y Prometheus da `up=0`. Antes era `up=1`. Queda para una tarea aparte.

## Acceptance Criteria

- [ ] #1 Los Jobs `mariadb-create-user-<user>` tienen el contenedor `create-user-<user>`, se recrean y terminan en `Complete`
- [ ] #2 immich declara el puerto `metrics` 8081, el emptyDir se llama `config` y `volumes` sigue el orden de sus montajes
- [ ] #3 Immich arranca (el init container genera `immich.json`) y `photos.` responde

## Implementation Plan

## Implementation Notes
