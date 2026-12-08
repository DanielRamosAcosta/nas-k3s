---
title: "Defaults F03 - URL de Argo CD en notificaciones"
status: To Do
priority: 3
labels: [argocd, bug]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F02 - ClusterRole de kube-state-metrics desactualizado]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 3
---

## Description

## 📌 TLDR

Fijar `global.domain` en el chart de Argo CD y quitar `configs.cm.url`.

## 🎯 Contexto funcional

Problema real 4: `argocd-notifications-cm` renderiza `argocdUrl: https://argocd.example.com`. Además elimina una opción B.

## ⚙️ Contexto técnico

- `lib/system/argocd/argocd.libsonnet`: `global.domain: argocd.danielramos.me`, quitar `configs.cm.url`.
- Verificado por render: el único otro cambio es el `argocdUrl`. La app `argocd` se sincroniza a sí misma: vigilar la sync.

## Acceptance Criteria

- [ ] #1 `argocdUrl` de notificaciones = `https://argocd.danielramos.me`
- [ ] #2 `configs.cm.url` eliminado; login SSO de Argo CD sigue funcionando
- [ ] #3 App `argocd` Synced/Healthy tras el despliegue
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
